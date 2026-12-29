### Kubernetes commands

1. Log check:
   ```bash
    kubectl logs -f deployment/auth -n habit-tracker
   ```
2. Build the image
   ```bash
    docker build -f user-service/auth/Dockerfile -t user-service:dev .
   ```
3. Restart

  ```bash
      kubectl rollout restart deployment auth -n habit-tracker
      ```
4. Restart Status
   ```bash
   kubectl rollout status deployment auth -n habit-tracker
   ```

5. Stop and start the service
   ```bash
   kubectl scale deployment auth --replicas=0 -n habit-tracker
   kubectl scale deployment auth --replicas=1 -n habit-tracker

   ```

6. Apply changes on k8s.

```bash
 kubectl apply -k k8s/    

   ```

7. Why the pod is restarted

   ```bash
   kubectl get pods -n habit-tracker -> find pod 
   kubectl describe pod <pod_adı> -n habit-tracker
   kubectl logs <pod_adı> -n habit-tracker --previous -> en son failin logu

   ```

8. Drop and recreate until going live

   ```bash

    kubectl exec -it postgres-0 -n habit-tracker -- psql -U postgres -d userdb -c "DROP SCHEMA public CASCADE; CREATE SCHEMA
    public;"

   ```