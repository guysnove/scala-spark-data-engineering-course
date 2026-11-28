-- Revenue per region on 9 November 2026, from the sales, stores and products tables.
SELECT st.region,
       COUNT(*)                                AS sales,
       ROUND(SUM(sa.quantity * sa.unit_price), 2) AS revenue
FROM sales sa
JOIN stores st ON st.store_id = sa.store_id
WHERE sa.quantity > 0
GROUP BY st.region
ORDER BY revenue DESC;
