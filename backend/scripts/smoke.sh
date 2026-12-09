#!/usr/bin/env bash
# End-to-end check of every endpoint against a running server.
set -u
BASE="${BASE:-http://127.0.0.1:8787}"
IMAGE="${IMAGE:-../ProflaneAndroid/app/src/main/res/drawable/scanner_viewfinder.jpg}"
BODY_IMAGE="${BODY_IMAGE:-../ProflaneAndroid/app/src/main/res/drawable/car_cx5.jpg}"
EMAIL="smoke.$(date +%s)@example.com"
fails=0

step() { printf '\n== %s\n' "$1"; }
check() { # $1 name, $2 file with body
  if [ -s "$2" ]; then printf 'ok   %s\n' "$1"; else printf 'FAIL %s\n' "$1"; fails=$((fails + 1)); fi
}

step "health"
curl -sf "$BASE/health" -o /tmp/smoke_health.json && cat /tmp/smoke_health.json && echo

step "signup"
curl -sf -X POST "$BASE/api/auth/signup" -H 'content-type: application/json' \
  -d "{\"name\":\"Alex Rivera\",\"email\":\"$EMAIL\",\"password\":\"proflane123\"}" \
  -o /tmp/smoke_signup.json
check signup /tmp/smoke_signup.json
TOKEN=$(sed -E 's/.*"token":"([^"]+)".*/\1/' /tmp/smoke_signup.json)
echo "token: ${TOKEN:0:12}..."

step "login"
curl -sf -X POST "$BASE/api/auth/login" -H 'content-type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"password\":\"proflane123\"}" -o /tmp/smoke_login.json
check login /tmp/smoke_login.json

step "bad password must fail"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/api/auth/login" \
  -H 'content-type: application/json' -d "{\"email\":\"$EMAIL\",\"password\":\"wrongpass\"}")
[ "$code" = "401" ] && echo "ok   401 on wrong password" || { echo "FAIL expected 401 got $code"; fails=$((fails+1)); }

step "me"
curl -sf "$BASE/api/me" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_me.json
check me /tmp/smoke_me.json
cat /tmp/smoke_me.json; echo

step "verify VIN (NHTSA decode)"
curl -sf -X POST "$BASE/api/vin/verify" -H "authorization: Bearer $TOKEN" \
  -H 'content-type: application/json' -d '{"query":"2HGFC2F69LH519034"}' -o /tmp/smoke_vin.json
check vin /tmp/smoke_vin.json
head -c 500 /tmp/smoke_vin.json; echo

step "verify plate"
curl -sf -X POST "$BASE/api/vin/verify" -H "authorization: Bearer $TOKEN" \
  -H 'content-type: application/json' -d '{"query":"7TRK924"}' -o /tmp/smoke_plate.json
check plate /tmp/smoke_plate.json

step "verify garbage must 404"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/api/vin/verify" \
  -H "authorization: Bearer $TOKEN" -H 'content-type: application/json' -d '{"query":"ZZZZZZZ"}')
[ "$code" = "404" ] && echo "ok   404 on unknown plate" || { echo "FAIL expected 404 got $code"; fails=$((fails+1)); }

step "marketplace"
curl -sf "$BASE/api/marketplace" -o /tmp/smoke_market.json
check marketplace /tmp/smoke_market.json
head -c 300 /tmp/smoke_market.json; echo

step "scan: start"
curl -sf -X POST "$BASE/api/scans" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_scan.json
check scan-start /tmp/smoke_scan.json
SCAN=$(sed -E 's/.*"id":"([^"]+)".*/\1/' /tmp/smoke_scan.json)
echo "scan: $SCAN"

for s in shape vin plate; do
  step "scan: $s"
  curl -sf -X POST "$BASE/api/scans/$SCAN/steps" -H "authorization: Bearer $TOKEN" \
    -F "step=$s" -F "image=@$IMAGE" -o "/tmp/smoke_scan_$s.json"
  check "scan-$s" "/tmp/smoke_scan_$s.json"
  head -c 320 "/tmp/smoke_scan_$s.json"; echo
done

step "scan: report present at the end"
grep -q '"report"' /tmp/smoke_scan_plate.json && echo "ok   report returned" || { echo "FAIL no report"; fails=$((fails+1)); }

step "saved: add"
curl -sf -X POST "$BASE/api/saved" -H "authorization: Bearer $TOKEN" \
  -H 'content-type: application/json' -d '{"vin":"JM3KFBCM5M0148291"}' -o /tmp/smoke_saved.json
check saved-add /tmp/smoke_saved.json
cut -c1-200 /tmp/smoke_saved.json; echo

step "saved: list"
curl -sf "$BASE/api/saved" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_saved_list.json
check saved-list /tmp/smoke_saved_list.json

step "saved: delete"
curl -sf -X DELETE "$BASE/api/saved/JM3KFBCM5M0148291" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_saved_del.json
check saved-delete /tmp/smoke_saved_del.json
grep -q 'JM3KFBCM5M0148291' /tmp/smoke_saved_del.json && { echo "FAIL still listed"; fails=$((fails+1)); } || echo "ok   removed"

step "body guide"
curl -sf "$BASE/api/inspect/guide" -o /tmp/smoke_guide.json
check guide /tmp/smoke_guide.json
grep -q '"lighting"' /tmp/smoke_guide.json && echo "ok   lighting rules present" || { echo "FAIL no lighting rules"; fails=$((fails+1)); }

step "body inspect: front panel"
curl -sf -X POST "$BASE/api/inspect" -H "authorization: Bearer $TOKEN" \
  -F vin=JM3KFBCM5M0148291 -F panel=Front -F "image=@$BODY_IMAGE" -o /tmp/smoke_inspect.json
check inspect /tmp/smoke_inspect.json
head -c 700 /tmp/smoke_inspect.json; echo
INS=$(sed -E 's/.*"id":"(ins_[^"]+)".*/\1/' /tmp/smoke_inspect.json)
grep -q '"box"' /tmp/smoke_inspect.json && echo "ok   defect boxes present" || { echo "FAIL no defect boxes"; fails=$((fails+1)); }
grep -q '"lighting"' /tmp/smoke_inspect.json && echo "ok   lighting verdict present" || { echo "FAIL no lighting verdict"; fails=$((fails+1)); }
grep -q '"paint"' /tmp/smoke_inspect.json && echo "ok   paint findings present" || { echo "FAIL no paint findings"; fails=$((fails+1)); }

step "body inspect: stored per panel"
curl -sf "$BASE/api/inspections/$INS" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_inspect_get.json
check inspect-get /tmp/smoke_inspect_get.json
curl -sf "$BASE/api/vehicles/JM3KFBCM5M0148291/inspections" -H "authorization: Bearer $TOKEN" \
  -o /tmp/smoke_inspect_list.json
check inspect-list /tmp/smoke_inspect_list.json

step "body inspect: image required"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/api/inspect" \
  -H "authorization: Bearer $TOKEN" -F vin=JM3KFBCM5M0148291 -F panel=Front)
[ "$code" = "400" ] && echo "ok   400 without a photo" || { echo "FAIL expected 400 got $code"; fails=$((fails+1)); }

step "plate registry"
curl -sf "$BASE/api/plates" -o /tmp/smoke_plates.json
check plates /tmp/smoke_plates.json
head -c 300 /tmp/smoke_plates.json; echo

step "plate lookup hits the registry"
curl -sf "$BASE/api/plates/8XLC318" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_plate_lookup.json
check plate-lookup /tmp/smoke_plate_lookup.json
grep -q '2T3P1RFV8KW034812' /tmp/smoke_plate_lookup.json && echo "ok   plate resolved to VIN" || { echo "FAIL wrong VIN"; fails=$((fails+1)); }

step "plate lookup: link a new pair, then read it back"
curl -sf -X POST "$BASE/api/plates" -H "authorization: Bearer $TOKEN" \
  -H 'content-type: application/json' -d '{"plate":"9ABC123","vin":"JM3KFBCM5M0148291","region":"CA"}' \
  -o /tmp/smoke_plate_add.json
check plate-add /tmp/smoke_plate_add.json
curl -sf "$BASE/api/plates/9ABC123" -H "authorization: Bearer $TOKEN" -o /tmp/smoke_plate_read.json
check plate-read /tmp/smoke_plate_read.json

step "plate lookup: unknown plate is a 404"
code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/plates/ZZZ999" -H "authorization: Bearer $TOKEN")
[ "$code" = "404" ] && echo "ok   404 on unknown plate" || { echo "FAIL expected 404 got $code"; fails=$((fails+1)); }

step "plate in verify"
curl -sf -X POST "$BASE/api/vin/verify" -H "authorization: Bearer $TOKEN" \
  -H 'content-type: application/json' -d '{"query":"9ABC123"}' -o /tmp/smoke_plate_verify.json
check plate-verify /tmp/smoke_plate_verify.json

step "recalls (NHTSA, real)"
curl -sf "$BASE/api/vehicles/JM3KFBCM5M0148291/recalls" -H "authorization: Bearer $TOKEN" \
  -o /tmp/smoke_recalls.json
check recalls /tmp/smoke_recalls.json
head -c 300 /tmp/smoke_recalls.json; echo

step "auth required"
code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/saved")
[ "$code" = "401" ] && echo "ok   401 without token" || { echo "FAIL expected 401 got $code"; fails=$((fails+1)); }

printf '\n----\nfailures: %s\n' "$fails"
[ "$fails" = "0" ]
