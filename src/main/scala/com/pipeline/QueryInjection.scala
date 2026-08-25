package com.pipeline

class QueryInjection {
  def q1(input: String): String = s"SELECT * FROM datasets WHERE id = '$input'"
  def q2(input: String): String = s"SELECT * FROM pipelines WHERE name = '$input'"
  def q3(input: String): String = s"UPDATE jobs SET status = 'completed' WHERE id = '$input'"
  def q4(input: String): String = s"DELETE FROM staging WHERE batch_id = '$input'"
  def q5(input: String): String = s"INSERT INTO audit_log VALUES ('$input', NOW())"
  def q6(input: String): String = s"SELECT COUNT(*) FROM records WHERE source = '$input'"
  def q7(input: String): String = s"SELECT * FROM transformations WHERE type LIKE '%$input%'"
  def q8(input: String): String = s"UPDATE metadata SET modified = NOW() WHERE key = '$input'"
  def q9(input: String): String = s"DELETE FROM cache WHERE tag = '$input'"
  def q10(input: String): String = s"SELECT * FROM history WHERE event = '$input'"
}
