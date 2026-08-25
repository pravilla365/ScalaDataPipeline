package com.pipeline

class QueryGenerator {
  def query1(input: String): String = s"SELECT * FROM users WHERE id = '$input'"
  def query2(input: String): String = s"SELECT * FROM events WHERE type = '$input'"
  def query3(input: String): String = s"UPDATE metrics SET value = 100 WHERE name = '$input'"
  def query4(input: String): String = s"DELETE FROM temp_data WHERE timestamp = '$input'"
  def query5(input: String): String = s"INSERT INTO logs VALUES ('$input', NOW())"
  def query6(input: String): String = s"SELECT * FROM datasets WHERE name LIKE '%$input%'"
  def query7(input: String): String = s"UPDATE pipeline_status SET status = 'running' WHERE job_id = '$input'"
  def query8(input: String): String = s"SELECT COUNT(*) FROM records WHERE category = '$input'"
  def query9(input: String): String = s"DELETE FROM cache WHERE key = '$input'"
  def query10(input: String): String = s"SELECT * FROM transformations WHERE id = '$input'"
}
