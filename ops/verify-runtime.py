"""Smoke-test the verified Docker image with a disposable Compose database."""
import argparse
import base64
import json
import os
import secrets
import subprocess
import time
import urllib.error
import urllib.request

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--image", default="hrverify-app", help="Local test image")
args = parser.parse_args()
project = "dymshercheck" + secrets.token_hex(6)
env = dict(os.environ, POSTGRES_PASSWORD=secrets.token_hex(24), DB_PASSWORD=secrets.token_hex(24),
           JWT_SECRET=base64.b64encode(secrets.token_bytes(32)).decode(),
           DEMO_PASSWORD="", SPRING_PROFILES_ACTIVE="prod")
compose = ["docker", "compose", "-p", project, "-f", "docker-compose.yml"]


def run(*args):
    return subprocess.check_output(args, text=True, env=env).strip()


def sql(statement):
    return run(*compose, "exec", "-T", "db", "psql", "-XAt", "-v", "ON_ERROR_STOP=1",
               "-U", "dymsher", "-d", "dymsher", "-c", statement)


def request(path, status, token=None, body=None):
    req = urllib.request.Request(url + path, headers={"Content-Type": "application/json"},
                                 data=json.dumps(body).encode() if body else None)
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        response = urllib.request.urlopen(req, timeout=5)
    except urllib.error.HTTPError as error:
        response = error
    if response.status != status:
        raise RuntimeError(f"{path} returned {response.status}, expected {status}")
    return json.load(response)


try:
    run("docker", "tag", args.image, project + "-app")
    run(*compose, "up", "-d", "--wait", "db")
    run(*compose, "run", "--rm", "--no-deps", "migrate")
    if sql("""SELECT has_schema_privilege('dymsher_runtime','public','CREATE')
           OR has_table_privilege('dymsher_runtime','audit_event','UPDATE,DELETE,TRUNCATE')
           OR EXISTS (SELECT FROM pg_tables WHERE tableowner='dymsher_runtime')""") != "f":
        raise RuntimeError("Excessive database privileges")
    container = run(*compose, "run", "-d", "--no-deps", "-p", "127.0.0.1::8080", "app")
    url = "http://" + run("docker", "port", container, "8080/tcp")
    for attempt in range(60):
        try:
            health = request("/actuator/health", 200)
            break
        except (OSError, RuntimeError):
            if attempt == 59:
                raise
            time.sleep(1)
    if health != {"status": "UP"}:
        raise RuntimeError(f"Unexpected health fields {list(health)}")
    processes = run("docker", "top", container, "-eo", "pid,uid").splitlines()[1:]
    if {line.split()[1] for line in processes} != {"10001"}:
        raise RuntimeError("Unexpected process UID")
    credentials = {"email": "check@example.org", "password": secrets.token_hex(20)}
    request("/api/auth/register", 200, body=dict(credentials, phone="+70000000000", adultConfirmed=True))
    if sql("SELECT count(*) FROM audit_event WHERE object_type='app_user'") != "1":
        raise RuntimeError("Expected one audited registration")
    # Only the disposable database owner provisions the synthetic administrator.
    sql("UPDATE app_user SET role='ADMIN' WHERE email='check@example.org'")
    token = request("/api/auth/login", 200, body=credentials)["accessToken"]
    request("/api/admin/accounts", 200, token)
    for path in ("/actuator/env", "/actuator/heapdump", "/actuator/configprops", "/actuator/beans",
                 "/actuator/mappings", "/actuator/loggers", "/swagger-ui/index.html",
                 "/swagger-ui.html", "/v3/api-docs"):
        for auth, status in ((None, 401), (token, 404)):
            if set(request(path, status, auth)) != {"code", "message", "requestId"}:
                raise RuntimeError("Unexpected diagnostic fields")
    print("PASS prod: UID 10001, restricted role, audit, health, login and 18 access checks")
finally:
    run(*compose, "down", "--volumes", "--remove-orphans")
    run("docker", "image", "rm", project + "-app")
