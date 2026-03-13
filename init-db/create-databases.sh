#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
  CREATE DATABASE bookitnow_users;
  CREATE DATABASE bookitnow_bookings;
  CREATE DATABASE bookitnow_payments;
  CREATE DATABASE bookitnow_notifications;
EOSQL
