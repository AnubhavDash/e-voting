#!/usr/bin/env bash
#
# (c) Copyright 2022 Swiss Post Ltd.
#
#

set -o errexit

echo "Unzipping builds result. Please wait..."
tar -xf build.tar.gz
echo "Unzipping complete!"

current_dir=$(pwd)

export EVOTING_DOCKER_HOME=$current_dir/evoting-e2e-dev
export DOCKER_REGISTRY=registry.gitlab.com/swisspost-evoting/e-voting/evoting-e2e-dev
export EVOTING_HOME=$current_dir/e-voting

echo "Starting e2e..."
cd evoting-e2e-dev
./prepare-e2e.sh
