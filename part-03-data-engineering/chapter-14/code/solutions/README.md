# Chapter 14 solutions

These programs reuse the chapter code and run inside `../claims-warehouse`, using its tables.

1. In `../claims-warehouse`, run `MakeSource`.
2. Run `ClaimsWarehouse dims`, then `scd`, then `facts`, then `marts`.
3. Then, here, run `sbt "runMain solutions.<Name>"`.

| Name | Exercise |
|---|---|
| TopProcedureCategories | Guided 4 |
| PaymentLag | Independent A |
| RollingPmpm | Independent B |
| PreventiveRate | Independent C |
