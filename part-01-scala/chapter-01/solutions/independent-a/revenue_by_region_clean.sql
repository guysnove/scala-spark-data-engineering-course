WITH unique_sales AS (SELECT DISTINCT * FROM sales)
SELECT st.region, COUNT(*) AS sales, ROUND(SUM(u.quantity * u.unit_price), 2) AS revenue
FROM unique_sales u JOIN stores st ON st.store_id = u.store_id
WHERE u.quantity > 0 AND datetime(u.sold_at) IS NOT NULL
GROUP BY st.region ORDER BY st.region;
