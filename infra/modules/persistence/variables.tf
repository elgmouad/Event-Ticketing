variable "name_prefix" {
  description = "Prefix of every resource name."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group that receives the disk."
  type        = string
}

variable "disk_size_gb" {
  description = "Size of the data disk in GB."
  type        = number
}

variable "tags" {
  description = "Tags applied to every resource."
  type        = map(string)
}
