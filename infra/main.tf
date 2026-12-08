locals {
  name_prefix = "${var.project}-${var.environment}"

  tags = {
    project     = var.project
    environment = var.environment
    managed_by  = "terraform"
  }
}

resource "azurerm_resource_group" "main" {
  name     = "rg-${local.name_prefix}"
  location = var.location
  tags     = local.tags
}

module "network" {
  source = "./modules/network"

  name_prefix         = local.name_prefix
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  vnet_cidr           = var.vnet_cidr
  public_subnet_cidr  = var.public_subnet_cidr
  private_subnet_cidr = var.private_subnet_cidr
  allowed_ssh_cidr    = var.allowed_ssh_cidr
  tags                = local.tags
}

module "persistence" {
  source = "./modules/persistence"

  name_prefix         = local.name_prefix
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  disk_size_gb        = var.data_disk_size_gb
  tags                = local.tags
}

module "compute" {
  source = "./modules/compute"

  name_prefix          = local.name_prefix
  location             = azurerm_resource_group.main.location
  resource_group_name  = azurerm_resource_group.main.name
  subnet_id            = module.network.public_subnet_id
  vm_size              = var.vm_size
  vm_zone              = var.vm_zone
  admin_username       = var.admin_username
  admin_ssh_public_key = var.admin_ssh_public_key
  data_disk_id         = module.persistence.data_disk_id
  tags                 = local.tags
}
