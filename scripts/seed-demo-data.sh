#!/usr/bin/env bash
set -euo pipefail

docker exec nightwatch-cassandra cqlsh -f "/opt/nightwatch/database/seeds/dev_seed.cql"
echo "Demo seed data applied."
