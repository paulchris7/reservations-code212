#!/usr/bin/env bash
set -euo pipefail

EXPECTED_DIGEST="${1:-}"
SUBMITTED_DIGEST="${2:-}"

if [ -z "$EXPECTED_DIGEST" ] || [ -z "$SUBMITTED_DIGEST" ]; then
  echo "Usage: $0 <digest_attendu> <digest_soumis>" >&2
  exit 2
fi

echo "Digest attendu (registre OCI) : ${EXPECTED_DIGEST}"
echo "Digest soumis                 : ${SUBMITTED_DIGEST}"

if [ "$EXPECTED_DIGEST" != "$SUBMITTED_DIGEST" ]; then
  echo "REFUS : le digest soumis ne correspond pas au digest verifie dans le registre OCI." >&2
  exit 1
fi

echo "OK : digest verifie et conforme a la provenance du build."
