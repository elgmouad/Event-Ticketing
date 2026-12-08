variable "subscription_id" {
  description = "Identifier of the Azure subscription that receives the resources."
  type        = string
}

variable "location" {
  description = "Azure region. It must be in the European Union (GDPR)."
  type        = string
  default     = "belgiumcentral"
}

variable "project" {
  description = "Short project name used in resource names."
  type        = string
  default     = "eventticketing"
}

variable "environment" {
  description = "Environment name used in resource names."
  type        = string
  default     = "dev"
}

variable "vm_size" {
  description = "Size of the virtual machine: 2 vCPU and 8 GiB. The Basv2 family has a quota of 10 vCPU in Belgium Central."
  type        = string
  default     = "Standard_B2as_v2"
}

variable "vm_zone" {
  description = "Availability zone of the virtual machine, or null to let Azure choose."
  type        = string
  default     = null
}

variable "admin_username" {
  description = "Administrator account on the virtual machine."
  type        = string
  default     = "azureuser"
}

variable "admin_ssh_public_key" {
  description = "SSH public key (one line, starting with ssh-ed25519 or ssh-rsa). Never the private key."
  type        = string
}

variable "allowed_ssh_cidr" {
  description = "The only address range allowed to reach port 22, for example 203.0.113.10/32."
  type        = string

  validation {
    condition     = can(cidrhost(var.allowed_ssh_cidr, 0)) && var.allowed_ssh_cidr != "0.0.0.0/0"
    error_message = "Use your own public address as a CIDR, for example 203.0.113.10/32. 0.0.0.0/0 is refused."
  }
}

variable "data_disk_size_gb" {
  description = "Size of the data disk that keeps the database files."
  type        = number
  default     = 32
}

variable "vnet_cidr" {
  description = "Address space of the virtual network."
  type        = string
  default     = "10.20.0.0/16"
}

variable "public_subnet_cidr" {
  description = "Subnet that holds the virtual machine."
  type        = string
  default     = "10.20.1.0/24"
}

variable "private_subnet_cidr" {
  description = "Subnet reserved for private services such as a managed database."
  type        = string
  default     = "10.20.2.0/24"
}
