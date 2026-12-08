output "resource_group_name" {
  description = "Resource group that holds every resource of this environment."
  value       = azurerm_resource_group.main.name
}

output "vm_public_ip" {
  description = "Public address of the virtual machine."
  value       = module.compute.public_ip
}

output "ssh_command" {
  description = "Command that opens a shell on the virtual machine."
  value       = "ssh ${var.admin_username}@${module.compute.public_ip}"
}

output "data_disk_id" {
  description = "Managed disk that keeps the database files."
  value       = module.persistence.data_disk_id
}
