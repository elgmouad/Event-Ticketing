output "data_disk_id" {
  description = "Identifier of the data disk."
  value       = azurerm_managed_disk.data.id
}
