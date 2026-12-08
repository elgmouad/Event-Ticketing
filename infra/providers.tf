terraform {
  required_version = ">= 1.9.0"

  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 4.0"
    }
  }

  # The remote state is configured at "terraform init" time with
  # -backend-config=backend.hcl (see backend.hcl.example). It lives in Azure Blob
  # Storage, which locks the state file while a command runs.
  backend "azurerm" {}
}

provider "azurerm" {
  features {}

  subscription_id = var.subscription_id
}
