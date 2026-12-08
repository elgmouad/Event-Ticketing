output "public_ip" {
  description = "Public address of the virtual machine."
  value       = azurerm_public_ip.main.ip_address
}
