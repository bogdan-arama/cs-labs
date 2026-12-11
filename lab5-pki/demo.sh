#!/usr/bin/env bash
# Full scenario of the laboratory work, run on a fresh PKI folder:
# CA creation, two users, signing and verification, a changed file, revocation of a key.
# Usage: PKI_CA_PASS=<passphrase> ./demo.sh     (the passphrase protects the CA key of the demo)

set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
export PKI_DIR="${PKI_DIR:-$PWD/pki-data}"

run() {
    printf '\n========================================================================\n'
    printf '$ ./pki.sh %s\n' "$*"
    printf '========================================================================\n'
    ./pki.sh "$@"
}

[[ -e "$PKI_DIR" ]] && { echo "[Error] $PKI_DIR already exists; delete it to run the demo again." >&2; exit 1; }
[[ -n "${PKI_CA_PASS:-}" ]] || { read -r -s -p "CA passphrase for the demo: " PKI_CA_PASS; echo; export PKI_CA_PASS; }

run init || exit 1
run issue alice
run issue bob
run list

# Alice signs the document and anybody holding the CA certificate can check it
run sign alice document.txt
run verify alice document.txt

# The document is changed after signing: the signature no longer matches
cp document.txt document-changed.txt
sed -i 's/11.12.2026/18.12.2026/' document-changed.txt
run verify alice document-changed.txt document.txt.alice.sig

# A signature of Alice presented as Bob's
run verify bob document.txt document.txt.alice.sig

# Bob signs, then his key is compromised and the CA revokes it
run sign bob document.txt
run verify bob document.txt
run revoke bob keyCompromise
run verify bob document.txt
run sign bob document.txt
run list

rm -f document-changed.txt
