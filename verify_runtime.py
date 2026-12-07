import json
import os
import pathlib
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import date, timedelta

ROOT = pathlib.Path(__file__).resolve().parent
JAR = ROOT / 'target/semester-study-planner-1.0.0.jar'
JAVA = os.environ.get('PLANNER_JAVA', 'java')


def request(base, path, method='GET', value=None):
    body = None if value is None else json.dumps(value).encode()
    req = urllib.request.Request(base + path, data=body, method=method,
                                 headers={'Content-Type': 'application/json'})
    try:
        response = urllib.request.urlopen(req, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        raw = response.read().decode()
        return response.status, json.loads(raw) if raw else None


def start(directory, port):
    environment = dict(os.environ, PORT=str(port), SERVER_ADDRESS='127.0.0.1',
                       DB_URL='jdbc:h2:file:' + str(directory / 'planner'))
    log = open(directory / 'startup.log', 'ab')
    process = subprocess.Popen([JAVA, '-jar', str(JAR)], cwd=ROOT, env=environment,
                               stdout=log, stderr=subprocess.STDOUT)
    log.close()
    for _ in range(150):
        if process.poll() is not None:
            raise RuntimeError((directory / 'startup.log').read_text()[-4000:])
        try:
            if request(f'http://127.0.0.1:{port}', '/api/info')[0] == 200:
                return process
        except OSError:
            pass
        time.sleep(0.2)
    process.terminate()
    process.wait(timeout=10)
    raise RuntimeError('Application did not start within 30 seconds')


def stop(process):
    process.terminate()
    process.wait(timeout=15)


def verify():
    if not JAR.exists():
        raise SystemExit('Build the application first: mvn clean verify')
    with socket.socket() as available:
        available.bind(('127.0.0.1', 0))
        port = available.getsockname()[1]
    base = f'http://127.0.0.1:{port}'
    checks = []
    with tempfile.TemporaryDirectory() as temporary:
        directory = pathlib.Path(temporary)
        process = start(directory, port)
        try:
            status, summary = request(base, '/api/tasks/summary')
            assert status == 200 and summary['total'] == 0
            yesterday = (date.fromisoformat(summary['today']) - timedelta(days=1)).isoformat()
            item = dict(title='Review transactions', course='Databases', notes='Fictional test task',
                        dueDate=yesterday, priority='HIGH', status='TODO')
            status, saved = request(base, '/api/tasks', 'POST', item)
            assert status == 201
            task_id = saved['id']
            path = f'/api/tasks/{task_id}'
            assert request(base, path)[1]['title'] == item['title']
            checks.append('create and retrieve')
            item.update(title='Review SQL transactions', status='IN_PROGRESS')
            assert request(base, path, 'PUT', item)[1]['status'] == 'IN_PROGRESS'
            params = urllib.parse.urlencode(dict(q='sql', priority='HIGH', status='IN_PROGRESS', overdue='true'))
            filtered = request(base, '/api/tasks?' + params)[1]
            assert len(filtered) == 1 and filtered[0]['id'] == task_id
            checks.append('edit and combined search, status, priority and overdue filters')
            summary = request(base, '/api/tasks/summary')[1]
            assert summary['total'] == 1 and summary['overdue'] == 1 and summary['completed'] == 0
            item['status'] = 'DONE'
            assert request(base, path, 'PUT', item)[0] == 200
            summary = request(base, '/api/tasks/summary')[1]
            assert summary['completed'] == 1 and summary['overdue'] == 0
            checks.append('completion and live dashboard statistics')
            assert request(base, '/api/tasks', 'POST', {})[0] == 400
            assert request(base, '/api/tasks/999999')[0] == 404
            checks.append('validation and missing records')
            with urllib.request.urlopen(base + '/', timeout=15) as page:
                assert page.status == 200 and 'Your study plan' in page.read().decode()
            checks.append('web interface availability')
        finally:
            stop(process)
        process = start(directory, port)
        try:
            status, saved = request(base, path)
            assert status == 200 and saved['status'] == 'DONE' and saved['title'] == item['title']
            checks.append('H2 persistence after a full process restart')
            assert request(base, path, 'DELETE')[0] == 204
            assert request(base, path)[0] == 404
            assert request(base, '/api/tasks/summary')[1]['total'] == 0
            checks.append('delete and clean empty state')
        finally:
            stop(process)
    print(json.dumps({'passed': checks, 'normal_database_unchanged': True}, indent=2))


if __name__ == '__main__':
    verify()
