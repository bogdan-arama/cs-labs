#!/usr/bin/env bash
# Internal PKI built with OpenSSL (Laboratory work no. 5: PKI and DSA).
#
#   ./pki.sh init                      create the root CA: RSA 4096 key, self-signed certificate, 3650 days
#   ./pki.sh issue  <user>             create the user's RSA 2048 key and a certificate valid 365 days
#   ./pki.sh revoke <user> [reason]    revoke the user's certificate and publish a new CRL
#   ./pki.sh sign   <user> <file>      sign the file with the user's private key (SHA-256 + RSA)
#   ./pki.sh verify <user> <file> [sig] check the certificate (chain, dates, CRL) and the signature
#   ./pki.sh list                      list the issued certificates and their status
#
# The CA private key is encrypted with AES-256; its passphrase is read from PKI_CA_PASS or asked once.
# The data folder is ./pki-data next to this script (override with PKI_DIR).

set -euo pipefail

# Git Bash on Windows would turn "/C=MD/..." into a Windows path; switch the conversion off.
export MSYS_NO_PATHCONV=1
export MSYS2_ARG_CONV_EXCL="*"

# A path that the openssl binary understands: on Git Bash the native Windows form C:/...
native_path() {
    if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else printf '%s' "$1"; fi
}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONFIG="$(native_path "$SCRIPT_DIR/openssl.cnf")"
PKI_DIR="${PKI_DIR:-$SCRIPT_DIR/pki-data}"

CA_BITS=4096
CA_DAYS=3650
USER_BITS=2048
USER_DAYS=365
ORG="UTM FAF-242"
CA_SUBJECT="/C=MD/L=Chisinau/O=$ORG/OU=Cryptography Laboratory/CN=FAF-242 Root CA"

info()  { printf '[Info] %s\n' "$*"; }
ok()    { printf '[OK] %s\n' "$*"; }
fail()  { printf '[Error] %s\n' "$*" >&2; exit 1; }
step()  { printf '\n--- %s ---\n' "$*"; }
show()  { printf '$ %s\n' "$*"; }

# Runs openssl from the PKI folder with the configuration of this script
ossl() { (cd "$PKI_DIR" && openssl "$@"); }

require_ca() {
    [[ -f "$PKI_DIR/ca/ca.crt" ]] || fail "The CA does not exist. Run: ./pki.sh init"
}

ask_ca_pass() {
    if [[ -z "${PKI_CA_PASS:-}" ]]; then
        read -r -s -p "CA passphrase: " PKI_CA_PASS
        echo
    fi
    [[ ${#PKI_CA_PASS} -ge 4 ]] || fail "The CA passphrase must have at least 4 characters."
    export PKI_CA_PASS
}

check_user_name() {
    [[ "${1:-}" =~ ^[A-Za-z0-9_-]{1,32}$ ]] || fail "User name must have 1-32 characters: letters, digits, _ or -."
}

user_dir() { printf '%s/users/%s' "$PKI_DIR" "$1"; }

cmd_init() {
    [[ -f "$PKI_DIR/ca/ca.crt" ]] && fail "The CA already exists in $PKI_DIR (delete the folder to start again)."
    ask_ca_pass

    step "Step 1. Folder structure and CA database"
    mkdir -p "$PKI_DIR"/{ca,certs,crl,newcerts,users}
    : > "$PKI_DIR/index.txt"
    echo 1000 > "$PKI_DIR/serial"
    echo 1000 > "$PKI_DIR/crlnumber"
    info "index.txt (issued certificates), serial = 1000, crlnumber = 1000"

    step "Step 2. Root private key: RSA $CA_BITS bits, encrypted with AES-256"
    show "openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:$CA_BITS -aes-256-cbc -out ca/ca.key"
    ossl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:$CA_BITS -aes-256-cbc \
        -pass env:PKI_CA_PASS -out ca/ca.key 2>/dev/null
    chmod 600 "$PKI_DIR/ca/ca.key"
    ossl pkey -in ca/ca.key -passin env:PKI_CA_PASS -noout -text 2>/dev/null | sed -n 1p

    step "Step 3. Self-signed CA certificate, valid $CA_DAYS days"
    show "openssl req -new -x509 -key ca/ca.key -days $CA_DAYS -sha256 -extensions v3_ca -subj \"$CA_SUBJECT\" -out ca/ca.crt"
    ossl req -config "$CONFIG" -new -x509 -key ca/ca.key -passin env:PKI_CA_PASS \
        -days $CA_DAYS -sha256 -extensions v3_ca -subj "$CA_SUBJECT" -out ca/ca.crt
    ossl x509 -in ca/ca.crt -noout -subject -issuer -serial -startdate -enddate
    ossl x509 -in ca/ca.crt -noout -ext basicConstraints,keyUsage

    step "Step 4. Empty certificate revocation list (CRL)"
    ossl ca -config "$CONFIG" -gencrl -passin env:PKI_CA_PASS -out crl/ca.crl 2>/dev/null
    ossl crl -in crl/ca.crl -noout -lastupdate -nextupdate
    ok "Root CA created in $PKI_DIR"
}

cmd_issue() {
    local user="${1:-}"
    check_user_name "$user"
    require_ca
    local dir; dir="$(user_dir "$user")"
    [[ -f "$dir/$user.crt" ]] && fail "User '$user' already has a certificate."
    ask_ca_pass
    mkdir -p "$dir"

    step "Step 1. Private key of $user: RSA $USER_BITS bits"
    show "openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:$USER_BITS -out users/$user/$user.key"
    ossl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:$USER_BITS -out "users/$user/$user.key" 2>/dev/null
    chmod 600 "$dir/$user.key"
    ossl pkey -in "users/$user/$user.key" -noout -text | sed -n 1p

    step "Step 2. Certificate signing request (CSR)"
    show "openssl req -new -key users/$user/$user.key -subj \"/C=MD/O=$ORG/CN=$user\" -out users/$user/$user.csr"
    ossl req -config "$CONFIG" -new -key "users/$user/$user.key" -sha256 \
        -subj "/C=MD/O=$ORG/CN=$user" -out "users/$user/$user.csr"
    ossl req -in "users/$user/$user.csr" -noout -verify 2>&1 | sed 's/^/CSR self-signature: /'

    step "Step 3. The CA signs the request: certificate valid $USER_DAYS days"
    show "openssl ca -batch -extensions usr_cert -days $USER_DAYS -in users/$user/$user.csr -out users/$user/$user.crt"
    ossl ca -config "$CONFIG" -batch -notext -extensions usr_cert -days $USER_DAYS \
        -passin env:PKI_CA_PASS -in "users/$user/$user.csr" -out "users/$user/$user.crt" 2>/dev/null \
        || fail "The CA refused the request."
    ossl x509 -in "users/$user/$user.crt" -noout -subject -issuer -serial -startdate -enddate
    ossl x509 -in "users/$user/$user.crt" -noout -ext keyUsage

    step "Step 4. Check the new certificate against the CA"
    ossl verify -CAfile ca/ca.crt "users/$user/$user.crt"
    ok "Key and certificate issued for $user"
}

cmd_revoke() {
    local user="${1:-}" reason="${2:-keyCompromise}"
    check_user_name "$user"
    require_ca
    local dir; dir="$(user_dir "$user")"
    [[ -f "$dir/$user.crt" ]] || fail "User '$user' has no certificate."
    case "$reason" in
        unspecified|keyCompromise|affiliationChanged|superseded|cessationOfOperation) ;;
        *) fail "Unknown reason '$reason'. Use keyCompromise, superseded, affiliationChanged, cessationOfOperation or unspecified." ;;
    esac
    ask_ca_pass

    step "Step 1. Mark the certificate of $user as revoked in the CA database"
    local serial; serial="$(ossl x509 -in "users/$user/$user.crt" -noout -serial | cut -d= -f2)"
    show "openssl ca -revoke users/$user/$user.crt -crl_reason $reason"
    ossl ca -config "$CONFIG" -passin env:PKI_CA_PASS -revoke "users/$user/$user.crt" \
        -crl_reason "$reason" 2>&1 | grep -v -e '^Using configuration' || true
    awk -F'\t' -v s="$serial" '$1 == "R" && $4 == s' "$PKI_DIR/index.txt" | grep -q . || fail "Revocation failed."

    step "Step 2. Publish a new CRL"
    show "openssl ca -gencrl -out crl/ca.crl"
    ossl ca -config "$CONFIG" -gencrl -passin env:PKI_CA_PASS -out crl/ca.crl 2>/dev/null
    ossl crl -in crl/ca.crl -noout -crlnumber -lastupdate -nextupdate
    ossl crl -in crl/ca.crl -noout -text | sed -n '/^Revoked Certificates/,/^ *Signature Algorithm/p' \
        | grep -v 'Signature Algorithm'
    ok "Certificate $serial of $user revoked ($reason). Its key can no longer produce valid signatures."
}

# Prints the verification result of the user's certificate; returns non-zero if it is not valid
check_certificate() {
    local user="$1"
    ossl verify -crl_check -CAfile ca/ca.crt -CRLfile crl/ca.crl "users/$user/$user.crt" 2>&1 \
        | grep -v -e '^$' | sed 's/^/Certificate: /'
    return "${PIPESTATUS[0]}"
}

cmd_sign() {
    local user="${1:-}" file="${2:-}"
    check_user_name "$user"
    require_ca
    [[ -f "$file" ]] || fail "File '$file' not found."
    local dir; dir="$(user_dir "$user")"
    [[ -f "$dir/$user.key" ]] || fail "User '$user' has no key. Run: ./pki.sh issue $user"
    local abs; abs="$(native_path "$(cd "$(dirname "$file")" && pwd)/$(basename "$file")")"
    local sig="$abs.$user.sig"

    step "Step 1. The certificate of $user must be valid (CA chain, dates, CRL)"
    if ! check_certificate "$user"; then
        fail "The certificate of $user is not valid: signing refused."
    fi

    step "Step 2. Hash the file with SHA-256 and sign the hash with the private key (RSA PKCS#1 v1.5)"
    show "openssl dgst -sha256 -sign users/$user/$user.key -out $(basename "$sig") $(basename "$file")"
    (cd "$(dirname "$file")" && openssl dgst -sha256 "$(basename "$file")") | sed 's/^/Hash: /'
    ossl dgst -sha256 -sign "users/$user/$user.key" -out "$sig" "$abs"
    printf 'Signature: %s bytes, begins with %s...\n' "$(wc -c < "$sig" | tr -d ' ')" \
        "$(od -An -tx1 -N16 "$sig" | tr -d ' \n')"
    ok "Signature written to $(basename "$sig")"
}

cmd_verify() {
    local user="${1:-}" file="${2:-}" sig="${3:-}"
    check_user_name "$user"
    require_ca
    [[ -f "$file" ]] || fail "File '$file' not found."
    [[ -n "$sig" ]] || sig="$file.$user.sig"
    [[ -f "$sig" ]] || fail "Signature '$sig' not found."
    local dir; dir="$(user_dir "$user")"
    [[ -f "$dir/$user.crt" ]] || fail "User '$user' has no certificate."
    local abs_file abs_sig
    abs_file="$(native_path "$(cd "$(dirname "$file")" && pwd)/$(basename "$file")")"
    abs_sig="$(native_path "$(cd "$(dirname "$sig")" && pwd)/$(basename "$sig")")"

    step "Step 1. Check the certificate of $user (CA chain, dates, CRL)"
    local cert_ok=0
    check_certificate "$user" || cert_ok=$?

    step "Step 2. Extract the public key from the certificate and check the signature"
    show "openssl dgst -sha256 -verify $user.pub -signature $(basename "$sig") $(basename "$file")"
    ossl x509 -in "users/$user/$user.crt" -noout -pubkey > "$dir/$user.pub"
    local sig_ok=0
    ossl dgst -sha256 -verify "users/$user/$user.pub" -signature "$abs_sig" "$abs_file" 2>/dev/null \
        | sed 's/^/Signature: /' || sig_ok=$?

    echo
    if [[ $cert_ok -eq 0 && $sig_ok -eq 0 ]]; then
        ok "VALID: the file was signed by $user and was not changed."
    elif [[ $sig_ok -ne 0 ]]; then
        printf '[Result] INVALID: the signature does not match the file (changed file or wrong signer).\n'
        return 1
    else
        printf '[Result] INVALID: the signature is correct, but the certificate of %s is not valid.\n' "$user"
        return 1
    fi
}

cmd_list() {
    require_ca
    step "Certificates issued by the CA (index.txt)"
    # index.txt: status, expiry date, revocation date[,reason], serial, file, subject (tab separated)
    awk -F'\t' 'BEGIN { printf "%-8s %-7s %-14s %-30s %s\n", "Status", "Serial", "Expires", "Revoked", "Subject" }
        { st = ($1 == "V") ? "Valid" : ($1 == "R") ? "Revoked" : "Expired"
          printf "%-8s %-7s %-14s %-30s %s\n", st, $4, $2, ($3 == "" ? "-" : $3), $6 }' "$PKI_DIR/index.txt"
}

usage() {
    sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'
    exit 1
}

case "${1:-}" in
    init)   cmd_init ;;
    issue)  cmd_issue "${2:-}" ;;
    revoke) cmd_revoke "${2:-}" "${3:-keyCompromise}" ;;
    sign)   cmd_sign "${2:-}" "${3:-}" ;;
    verify) cmd_verify "${2:-}" "${3:-}" "${4:-}" ;;
    list)   cmd_list ;;
    *)      usage ;;
esac
