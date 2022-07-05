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
    -*|--*)
      echo "Unknown option $1"
      exit 1
      ;;
  esac
done

echo "Cloning e-voting $evoting_version branch..."

git clone https://gitlab.com/swisspost-evoting/e-voting/e-voting.git

# Get into e-voting and get associated crypto-primitives versions
cd e-voting
if [ $evoting_version != "master" ]; then
  git checkout evoting-$evoting_version
fi
crypto_primitives_version=$(grep -oP "(?<=<crypto-primitives.version\>).*(?=</crypto-primitives.version>)" evoting-dependencies/pom.xml)
crypto_primitives_ts_version=$(grep -oP "(?<=<crypto-primitives-ts.version\>).*(?=</crypto-primitives-ts.version>)" evoting-dependencies/pom.xml)
crypto_primitives_domain_version=$(grep -oP "(?<=<crypto-primitives-domain.version\>).*(?=</crypto-primitives-domain.version>)" evoting-dependencies/pom.xml)
cd ..

# Clone each associated crypto-primitives libraries in associated versions

# crypto-primitives
git clone https://gitlab.com/swisspost-evoting/crypto-primitives/crypto-primitives.git
cd crypto-primitives
git checkout crypto-primitives-$crypto_primitives_version
cd ..

# crypto-primitives-ts
git clone https://gitlab.com/swisspost-evoting/crypto-primitives/crypto-primitives-ts.git
cd crypto-primitives-ts
git checkout crypto-primitives-ts-$crypto_primitives_ts_version
cd ..

# crypto-primitives-domain
git clone https://gitlab.com/swisspost-evoting/crypto-primitives/crypto-primitives-domain.git
cd crypto-primitives-domain
git checkout crypto-primitives-domain-$crypto_primitives_domain_version
cd ..

# check no mismatch between crypto-primitives version in evoting vs in crypto-primitives-domain. Stops otherwise.
crypto_primitives_version_from_domain=$(grep -oP "(?<=<crypto-primitives.version\>).*(?=</crypto-primitives.version>)" crypto-primitives-domain/pom.xml)
if [ "$crypto_primitives_version_from_domain" != "$crypto_primitives_version" ]; then
	echo "Mismatch of crypto-primitives versions!"
	exit 1
fi

# Build 
# Maven options to clean install while skipping tests execution and ensuring parallel build where possible. 
# The command avoids also the transfer progress logging and makes maven outputs quiet.
maven_options="clean install -DskipTests -T 1.5C --no-transfer-progress -q"

echo "Building crypto-primitives $crypto_primitives_version. Please wait..."
cd crypto-primitives
mvn $maven_options
cd ..
echo "Crypto-primitives successfully built!"

echo "Building crypto-primitives-ts $crypto_primitives_ts_version. Please wait..."
cd crypto-primitives-ts
mvn $maven_options
cd ..
echo "Crypto-primitives-ts successfully built!"

echo "Building crypto-primitives-domain $crypto_primitives_domain_version. Please wait..."
cd crypto-primitives-domain
mvn $maven_options
cd ..
echo "Crypto-primitives-domain successfully built!"

echo "Building e-voting $evoting_version. Please wait..."
cd e-voting
mvn $maven_options
cd ..
echo "E-voting successfully built!"

# Clone evoting-e2e-dev
git clone https://gitlab.com/swisspost-evoting/e-voting/evoting-e2e-dev.git

# Archive result of builds and evoting-e2e-dev into a build.tar.gz file.
echo "Creating archive of builds into build.tar.gz. Please wait..."
export_default_folders="e-voting/ evoting-e2e-dev/"
if [ $fullexport == "true" ]; then
  tar czf build.tar.gz $export_default_folders crypto-primitives/ crypto-primitives-ts/ crypto-primitives-domain/
else
  tar czf build.tar.gz $export_default_folders
fi

mv build.tar.gz /home/baseuser/data
echo "Creating archive complete!"
