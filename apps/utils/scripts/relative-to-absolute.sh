#!/usr/bin/env bash
set -Eeuo pipefail

for var in "$@"; do
	case "$var" in
	/*) echo "$var" ;;
	*) echo "$PWD/$var" ;;
	esac
done
