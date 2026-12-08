variable "name_prefix" {
  description = "Prefix of every resource name."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group that receives the virtual machine."
  type        = string
}

variable "subnet_id" {
  description = "Subnet of the network interface."
  type        = string
}

variable "vm_size" {
  description = "Size of the virtual machine."
  type        = string
}

variable "vm_zone" {
  description = "Availability zone of the virtual machine, or null to let Azure choose."
  type        = string
  default     = null
}

variable "admin_username" {
  description = "Administrator account."
  type        = string
}

variable "admin_ssh_public_key" {
  description = "SSH public key of the administrator."
  type        = string
}

variable "data_disk_id" {
  description = "Managed disk attached to the virtual machine."
  type        = string
}

variable "tags" {
  description = "Tags applied to every resource."
  type        = map(string)
}
