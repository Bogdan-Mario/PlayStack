output "db_endpoint" {
  description = "Adresa (linkul) bazei de date RDS"
  value       = aws_db_instance.vector_db.endpoint
}
