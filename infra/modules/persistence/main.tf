# Block storage that keeps the PostgreSQL files when the virtual machine is replaced.
resource "azurerm_managed_disk" "data" {
  name                 = "disk-${var.name_prefix}-data"
  location             = var.location
  resource_group_name  = var.resource_group_name
  storage_account_type = "StandardSSD_LRS"
  create_option        = "Empty"
  disk_size_gb         = var.disk_size_gb
  tags                 = var.tags
}
