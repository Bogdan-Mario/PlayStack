# DECISIONS-DEVOPS.md — Infrastructure decisions

Document at least 3 decisions specific to the infrastructure.

## Format

### Decision 1: Using Helm to deploy the Vector API application
Why:  Helm allowed me to create templates for variables and inject Kubernetes Secrets securely at runtime, fully automating our CI/CD pipeline.
Rejected alternative: Static YAML files using `kubectl apply -f`. I rejected these files because it would require either hardcoding passwords or developing complex and error-prone custom bash scripts.

### Decisions 2: Running the CI/CD pipeline through a GitHub Actions Self-Hosted Runner installed directly on the EC2 instance
Why: This provided direct and secure integration with our internal Kubernetes cluster without opening dangerous firewall ports to the public internet.
Rejected alternative: GitHub-hosted public runners. We rejected this because it would have forced us to publicly expose our Kubernetes control plane API to the internet, creating a massive security vulnerability.

### Decisions 3: Implementing Kubernetes Secrets to protect the AWS RDS credentials
Why: This decision completely decouples the database password from the application code, ensuring the secret is never accidentally pushed to the public GitHub repository.
Rejected alternative: Storing the password in a local `.env` file included directly within the Docker image. We rejected this because compromising the image would immediately expose the database credentials.

## Troubleshooting

Document at least 3 real problems you hit and how you solved them.

### Problem 1

What failed: A security breach temporarily exposed our RDS password in plain text on GitHub (inside variables.tf). On Terraform Database.
What we tried / How we fixed it: We immediately rotated the password within the AWS RDS instance. We then used the `git filter-repo` command to scan and permanently erase the exposed secret from the entire Git history. Finally, we executed `git push --force` to irreversibly rewrite the history on the public repository. (The old password is now set to 
 
### Problem 2
What failed: The GitHub Actions CI/CD pipeline consistently remained stuck in the "Waiting for a runner" stage.
What we tried / How we fixed it: We discovered that the runner process was dying every time the SSH terminal was closed. We fixed this by running the process in the background as a daemon using the command `nohup ./run.sh &`.

### Problem 3
What failed: The k6 stress test reported "Connection refused" on port 5000 and failed to attack the API.
What we tried / How we fixed it: The cluster had completely isolated the application internally. To fix this and properly direct the load test traffic, we created a temporary internal tunnel using the command `nohup kubectl port-forward svc/vector-api-service 5000:80 &`.

## k6 load test results

The application started to experience real resource pressure (CPU spike > 50%) at approximately ~50-80 RPS (Requests Per Second).
We observed that the main "bottleneck" is the CPU processing power within the Python container, caused by the complex mathematical operations performed on vectors.
The HPA (Horizontal Pod Autoscaler) system reacted perfectly: the moment the critical processing threshold was reached, it automatically triggered horizontal scaling. It spun up new replicas that evenly distributed the attack load and maintained a stable platform state.

---

## What I learned

Working with people I just met was both challenging and incredibly rewarding. At first, aligning our different technical backgrounds required extra communication, but we quickly found our rhythm by clearly dividing responsibilities while maintaining constant syncs.
Whenever I was stuck, especially on complex issues like debugging the Kubernetes port-forwarding or fixing the GitHub Actions runner, the collaborative environment really shined. We brainstormed solutions together, and relying on team input helped us pivot quickly from frustration to a functioning infrastructure.
There were moments of disagreement, mostly regarding how to handle the exposed database credentials. We ultimately decided to prioritize security over convenience by completely rewriting the Git history and implementing Kubernetes Secrets, guided by DevSecOps best practices.
I naturally took on a leadership role for the infrastructure pipeline, guiding the deployment strategy and ensuring everyone's code could run securely in the cloud. It felt empowering to connect the dots between all our different applications and make them work as a single ecosystem.
Before this hackathon, I didn't fully realize how crucial it is to run CI/CD runners securely in the background or how quickly an exposed secret can compromise an entire cloud environment. Now, I have hands-on experience building a fully automated, self-healing, and auto-scaling production cluster from scratch.