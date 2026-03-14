#!/usr/bin/env bash
# Change my password (customer1 example)
# Replace the token with a fresh one from "Get Token (customer1)" if expired.

curl -X PUT 'http://localhost:8080/api/profile/password' \
  -H 'Authorization: Bearer eyJraWQiOiIzZjYyYTZhYi1lODI3LTQ0OGEtOTcxNy0yYWVjNTk3ZDRmZGYiLCJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJodHRwOi8vbG9jYWxob3N0OjgwODAiLCJzdWIiOiJjdXN0b21lcjEiLCJyb2xlIjoiQ1VTVE9NRVIiLCJleHAiOjE3NzM0ODc3OTQsImlhdCI6MTc3MzQ4NDE5NH0.sFX2LVA18ct49IS-VcKvhXafZIZna_f0BDYXf-P3xa3L31AuAUFycTZtkZqBY-45wemKZAzKpBIIG7PB5fVpezsYGJZH1KMX2YDS3VU1AIQAiuDHtgVpUL1mRlikRoFfV6O3BmBIG3A3bv7z5e1-qJXwrfxeBioPzptq3-Ov1e8Oo8slbxriVnX6cA82Ry1cSAhcjWBjgj0xxgftZIMg73n-WyNtYACisHxStn09ZGpLnR6PCBmDAOlcSUIiKoi1Zr0E04_QpTrS7yWzzYk19AoUcs9ygAfH1WCdfvkx4nmnHiWLwq0f0VwGBtXYqAn2hKppbdfFE3x_9SSx8daFTA' \
  -H 'Content-Type: application/json' \
  -d '{
  "currentPassword": "customer1",
  "newPassword": "customer123"
}'
