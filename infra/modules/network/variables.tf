variable "name_prefix" {
  description = "Prefix of every resource name."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group that receives the network."
  type        = string
}

variable "vnet_cidr" {
  description = "Address space of the virtual network."
  type        = string
}

variable "public_subnet_cidr" {
  description = "Subnet that is reachable from the internet through its security group."
  type        = string
}

variable "private_subnet_cidr" {
  description = "Subnet with no inbound access from the internet."
  type        = string
}

variable "allowed_ssh_cidr" {
  description = "The only address range allowed to reach port 22."
  type        = string
}

variable "tags" {
  description = "Tags applied to every resource."
  type        = map(string)
}
