#!/usr/bin/env bash
#
# (c) Copyright 2022 Swiss Post Ltd.
#
#

set -o errexit

evoting_version="master"
fullexport="false"
while [[ $# -gt 0 ]]; do
  case $1 in
    -v|--version)
      evoting_version="$2"
      shift
      shift
      ;;
    -fe|--fullexport)
      fullexport="true"
      shift
      ;;
    -ms|--maven-settings)
          mvn_settings="-s $2"
          shift
          shift
          ;;
    -*|--*)
      echo "Unknown option $1"
      exit 1
      ;;
  esac
done

echo "Installing the iaikPkcs11Wrapper into Maven local repository"
mvn install:install-file $mvn_settings -Dfile=/resources/iaik.jar -DgroupId=iaik -DartifactId=iaikPkcs11Wrapper -Dversion=1.6.2 -Dpackaging=jar

echo "Cloning e-voting $evoting_version branch..."

# Get into e-voting and get associated crypto-primitives versions
if [ $evoting_version != "master" ]; then
  git clone -b evoting-$evoting_version https://gitlab.com/swisspost-evoting/e-voting/e-voting.git
else
  git clone -b $evoting_version https://gitlab.com/swisspost-evoting/e-voting/e-voting.git
fi
crypto_primitives_version=$(grep -oP "(?<=<crypto-primitives.version\>).*(?=</crypto-primitives.version>)" e-voting/evoting-dependencies/pom.xml)
crypto_primitives_ts_version=$(grep -oP "(?<=<crypto-primitives-ts.version\>).*(?=</crypto-primitives-ts.version>)" e-voting/evoting-dependencies/pom.xml)
crypto_primitives_domain_version=$(grep -oP "(?<=<crypto-primitives-domain.version\>).*(?=</crypto-primitives-domain.version>)" e-voting/evoting-dependencies/pom.xml)

# Clone each associated crypto-primitives libraries in associated versions

# crypto-primitives
git clone -b crypto-primitives-$crypto_primitives_version https://gitlab.com/swisspost-evoting/crypto-primitives/crypto-primitives.git

# crypto-primitives-ts
git clone -b crypto-primitives-ts-$crypto_primitives_ts_version https://gitlab.com/swisspost-evoting/crypto-primitives/crypto-primitives-ts.git

# crypto-primitives-domain
git clone -b crypto-primitives-domain-$crypto_primitives_domain_version https://gitlab.com/swisspost-evoting/crypto-primitives/crypto-primitives-domain.git

# check no mismatch between crypto-primitives version in evoting vs in crypto-primitives-domain. Stops otherwise.
crypto_primitives_version_from_domain=$(grep -oP "(?<=<crypto-primitives.version\>).*(?=</crypto-primitives.version>)" crypto-primitives-domain/pom.xml)
if [ "$crypto_primitives_version_from_domain" != "$crypto_primitives_version" ]; then
	echo "Mismatch of crypto-primitives versions!"
	exit 1
fi

# Build 
# Maven options to clean install while skipping tests execution and ensuring parallel build where possible. 
# The command avoids also the transfer progress logging and makes maven outputs quiet.
maven_options="clean install -DskipTests -T 1.5C --no-transfer-progress -q $mvn_settings"

echo "Building crypto-primitives $crypto_primitives_version. Please wait..."
mvn $maven_options -f crypto-primitives
echo "Crypto-primitives successfully built!"

echo "Building crypto-primitives-ts $crypto_primitives_ts_version. Please wait..."
mvn $maven_options -f crypto-primitives-ts
echo "Crypto-primitives-ts successfully built!"

echo "Building crypto-primitives-domain $crypto_primitives_domain_version. Please wait..."
mvn $maven_options -f crypto-primitives-domain
echo "Crypto-primitives-domain successfully built!"

echo "Building e-voting $evoting_version. Please wait..."
mvn $maven_options -f e-voting
echo "E-voting successfully built!"

echo "Creating hashes_256.txt file. Please wait..."
find_file_selection=" -not -path "*/.m2/*" -a
(
-name "control-components*.jar"
-o -name "*-rest.war"
-o -name "*message-broker-orchestrator-*.jar"
-o -name "*secure-data-manager-*.zip"
-o -name "*voter-portal-*.zip"
)"
true > hashes_256.txt
find e-voting \( $find_file_selection \) -exec sha256sum {} >> hashes_256.txt \;

# Clone evoting-e2e-dev
git clone https://gitlab.com/swisspost-evoting/e-voting/evoting-e2e-dev.git

# Archive result of builds and evoting-e2e-dev into a build.tar.gz file.
echo "Creating archive of builds into build.tar.gz. Please wait..."
export_default_folders="e-voting/ evoting-e2e-dev/ hashes_256.txt"
if [ $fullexport == "true" ]; then
  tar czf build.tar.gz $export_default_folders crypto-primitives/ crypto-primitives-ts/ crypto-primitives-domain/
else
  tar czf build.tar.gz $export_default_folders
fi

mv build.tar.gz /home/baseuser/data
echo "Creating archive complete!"