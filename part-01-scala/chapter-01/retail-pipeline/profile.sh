#!/usr/bin/env bash
# Chapter 1, guided exercise 2: profile one day's raw file with ordinary terminal tools.
F=${1:-data/landing/sales_2026-11-09.csv}
echo "lines:            $(wc -l < "$F")"                          # one header line + one line per sale
echo "impossible times: $(grep -c '25:61' "$F")"                  # the planted impossible time
echo "negative qty:     $(grep -c ',-' "$F")"                     # a comma followed by a minus sign
echo "missing store:    $(grep -c ':[0-9][0-9],,P' "$F")"         # time, then an empty store, then a product
echo "duplicated ids:   $(cut -d, -f1 "$F" | sort | uniq -d | wc -l)"   # ids that appear more than once
