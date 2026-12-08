# Infrastructure as code (Milestone 3)

Terraform creates the Azure infrastructure that will run the Docker Compose application: a network, one virtual machine (IaaS) and a data disk. Everything is declared in code and can be destroyed with one command, which keeps the cost under control.

## Why Belgium Central

The Azure for Students subscription has a policy that allows only five regions: `norwayeast`, `germanywestcentral`, `belgiumcentral`, `switzerlandnorth` and `polandcentral`. Only three are in the European Union, which the course requires for the GDPR. The checks with `az vm list-skus` and `az vm list-usage` showed that `belgiumcentral` is the only one of the three that offers small virtual machines to this subscription (830 sizes visible, against 106 in Poland and only large `D v7` sizes in Germany). Its quota is 6 vCPU in total and 10 for the `Basv2` family. The checks are kept in `docs/evidence/hito3/`.

## What is created

| Layer | Resources | Module |
|---|---|---|
| Network | Virtual network, public and private subnets, one security group and one route table per subnet | `modules/network` |
| Compute | Linux virtual machine (`Standard_B2as_v2`: 2 vCPU, 8 GiB; Ubuntu 24.04), public IP, network interface. Docker is installed at first start | `modules/compute` |
| Persistence | Managed data disk, attached to the machine and mounted on `/srv/data` | `modules/persistence` |

All resources are in one resource group, `rg-eventticketing-dev`, in the EU region `belgiumcentral` (Brussels).

**Least privilege.** The public security group allows ports 80 and 443 from the internet and port 22 only from your own address (`allowed_ssh_cidr`, and `0.0.0.0/0` is refused). Password sign-in is disabled on the machine: only an SSH key works. The private subnet accepts nothing from the internet.

## Secrets and state

- The remote state lives in Azure Blob Storage, in a separate resource group, so `terraform destroy` never deletes it. The blob lease locks the state while a command runs.
- Access uses your Azure sign-in (`az login`). No storage key and no password is written anywhere.
- `terraform.tfvars`, `backend.hcl` and every state file are ignored by Git. Only the `*.example` files are committed.

## One-time preparation

1. Install the Azure CLI and Terraform, then run `az login`.
2. Create the state storage (the name of the storage account must be unique in Azure, 3 to 24 lowercase letters and digits):

```
az group create --name rg-eventticketing-tfstate --location belgiumcentral
az storage account create --name <storage-account> --resource-group rg-eventticketing-tfstate --location belgiumcentral --sku Standard_LRS --min-tls-version TLS1_2 --allow-blob-public-access false --allow-shared-key-access false
az storage account blob-service-properties update --account-name <storage-account> --resource-group rg-eventticketing-tfstate --enable-versioning true
az storage container create --name tfstate --account-name <storage-account> --auth-mode login
```

3. Give yourself the right to read and write the state, then wait a few minutes:

```
az role assignment create --assignee-object-id $(az ad signed-in-user show --query id -o tsv) --assignee-principal-type User --role "Storage Blob Data Contributor" --scope $(az storage account show --name <storage-account> --resource-group rg-eventticketing-tfstate --query id -o tsv)
```

4. Create an SSH key if you have none: `ssh-keygen -t ed25519`. Only the public key (`.pub`) goes into Terraform.
5. In `infra/`, copy `backend.hcl.example` to `backend.hcl` and `terraform.tfvars.example` to `terraform.tfvars`, then replace the values.

## Daily commands

```
cd infra
terraform init -backend-config=backend.hcl
terraform fmt -recursive
terraform validate
terraform plan
terraform apply
terraform destroy
```

`terraform plan` shows what would change and changes nothing. `terraform apply` creates or corrects resources. `terraform destroy` removes everything in the environment resource group.

## Reconciler experiment

The experiment follows the four phases of the course. Evidence files are in `docs/evidence/hito3/`.

| Phase | Action | Evidence |
|---|---|---|
| 1. Desired state | `terraform apply` creates the infrastructure from code | _to be added_ |
| 2. Drift | In the Azure portal, change a rule of the public security group by hand | _to be added_ |
| 3. Observation | `terraform plan` lists the exact difference between code and cloud | _to be added_ |
| 4. Reconciliation | `terraform apply` brings the resource back to the declared state | _to be added_ |

## Teardown verification

`terraform destroy` is run at the end of every session. The evidence is the command output and the empty resource group in the portal. _To be added._

## Cost

The credit of the Azure for Students subscription is 91 USD. The machine is billed while it exists, so the environment is destroyed after each work session. The state storage costs almost nothing.

## Checks in CI

The CI job `Terraform validation` runs `terraform fmt -check`, `terraform init -backend=false` and `terraform validate`. It needs no Azure credentials and creates nothing.
