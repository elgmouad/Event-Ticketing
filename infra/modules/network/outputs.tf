output "public_subnet_id" {
  description = "Subnet that receives the virtual machine."
  value       = azurerm_subnet.public.id
}

output "private_subnet_id" {
  description = "Subnet reserved for private services."
  value       = azurerm_subnet.private.id
}
