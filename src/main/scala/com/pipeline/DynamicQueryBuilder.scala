package com.pipeline

class DynamicQueryBuilder {
  def buildSelectQuery(tableName: String, columnName: String, value: String): String = {
    s"SELECT * FROM $tableName WHERE $columnName = '$value'"
  }

  def buildUpdateQuery(tableName: String, columnName: String, newValue: String, whereClause: String): String = {
    s"UPDATE $tableName SET $columnName = '$newValue' WHERE $whereClause"
  }

  def buildDeleteQuery(tableName: String, condition: String): String = {
    s"DELETE FROM $tableName WHERE $condition"
  }

  def buildInsertQuery(tableName: String, data: String): String = {
    s"INSERT INTO $tableName VALUES ($data)"
  }

  def buildFilteredQuery(baseQuery: String, userFilter: String): String = {
    s"$baseQuery AND $userFilter"
  }

  def buildComplexQuery(tables: String, joins: String, conditions: String): String = {
    s"SELECT * FROM $tables $joins WHERE $conditions"
  }

  def buildSearchQuery(table: String, searchTerm: String): String = {
    s"SELECT * FROM $table WHERE content LIKE '%$searchTerm%'"
  }

  def buildSortedQuery(table: String, sortField: String): String = {
    s"SELECT * FROM $table ORDER BY $sortField"
  }
}
