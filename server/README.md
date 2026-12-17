# WorshipHim AI Minus-One Server (OCI Always Free ARM64)

Self-hosted FastAPI + Docker server using `audio-separator` (ONNX Runtime) to strip vocals cleanly from worship tracks and cache `.m4a` instrumentals.

## 1. Create an OCI Always Free ARM VM
1. Sign in to **Oracle Cloud Infrastructure (OCI)** -> **Compute** -> **Instances** -> **Create Instance**.
2. Choose **Image**: `Canonical Ubuntu 22.04` or `24.04` (`aarch64`).
3. Choose **Shape**: `VM.Standard.A1.Flex` (Always Free eligible) -> **4 OCPUs**, **24 GB RAM**, **50–100 GB Boot Volume**.
4. Add your SSH public key and create the instance.

## 2. Open Firewall Ports (OCI + Ubuntu)
1. In OCI Console -> **VCN** -> **Security Lists** -> **Default Security List**:
   - Add **Ingress Rule**: Source `0.0.0.0/0`, Protocol `TCP`, Destination Port `8080` (or `80, 443` if using Caddy HTTPS).
2. SSH into the VM and open Ubuntu's default `iptables` / `ufw`:
   ```bash
   sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 8080 -j ACCEPT
   sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
   sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
   sudo netfilter-persistent save
   ```

## 3. Install Docker & Start the Server
```bash
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
newgrp docker

# Copy the server/ folder to your VM, then:
cd server
cp .env.example .env
nano .env   # Set a strong API_KEY

docker compose up -d --build
```

Verify it is running:
```bash
curl http://localhost:8080/health
```

> **Note:** On the first separation request, `audio-separator` downloads `UVR-MDX-NET-Inst_HQ_3.onnx` into `./models` (~60 MB). Subsequent requests reuse both the cached model and cached `.m4a` instrumentals in `./cache`.

## 4. Configure WorshipHim Music App
1. Open **Settings** -> **AI Minus-One Server**.
2. Enter your **Server URL** (e.g. `https://minusone.yourdomain.com` or `http://<OCI_PUBLIC_IP>:8080`).
3. Enter the same **API Key** from `.env` (if set).
4. In **Karaoke Lyrics**, tap **AI Minus-One** to generate and play the separated instrumental.
