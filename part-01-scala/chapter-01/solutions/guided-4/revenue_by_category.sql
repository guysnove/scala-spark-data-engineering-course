-- Guided exercise 4: revenue by product category, 9 November (raw data, like revenue_by_region.sql)
SELECT p.category,
       COUNT(*)                                  AS sales,
       SUM(s.quantity)                           AS items,
       ROUND(SUM(s.quantity * s.unit_price), 2)  AS revenue
FROM sales s
JOIN products p ON p.product_id = s.product_id
WHERE s.quantity > 0
GROUP BY p.category
ORDER BY revenue DESC;
