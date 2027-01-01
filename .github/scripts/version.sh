#!/usr/bin/env bash
# version.sh last|small|medium|big   Prints the version of the last published release, or of the next one:
# after 0.1.0, small is 0.1.1, medium is 0.2.0 and big is 1.0.0. The first release is 0.1.0.
# Publishing a release makes its tag, so a draft that's deleted doesn't use up a number.
set -euo pipefail
tags="$(git ls-remote --tags origin 'v*')"
last="$(sed -nE 's#.*refs/tags/v([0-9]+\.[0-9]+\.[0-9]+)$#\1#p' <<< "$tags" | sort -V | tail -n 1)"
if [ -z "$last" ]; then echo 0.1.0; exit; fi
IFS=. read -r big medium small <<< "$last"
# Android's number has room for two digits of each
case "$1" in
  last) ;;
  small) small=$((small + 1)); if [ $small -gt 99 ]; then small=0; medium=$((medium + 1)); fi;;
  medium) small=0; medium=$((medium + 1));;
  big) small=0; medium=0; big=$((big + 1));;
  *) echo "Unknown step: $1" >&2; exit 2;;
esac
if [ $medium -gt 99 ]; then medium=0; big=$((big + 1)); fi
echo "$big.$medium.$small"
