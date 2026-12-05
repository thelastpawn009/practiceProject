# TODO Task Tracker

An in-memory, multi-user TODO app with deadlines, tags, future tasks, an activity log and statistics.

## Run

Run `DemoApplication`. The API starts on `http://localhost:8888`. Every request identifies the user with the `X-User-Id` header. Dates use ISO format, for example `2026-12-10T18:00:00`.


## Example requests

The task ids (`T-1`, `T-2`, ...) assume you run these in order on a freshly started app.

### Add tasks

```bash
# T-1: task with a deadline and tags
curl -X POST localhost:8888/tasks -H 'X-User-Id: alice' -H 'Content-Type: application/json' \
  -d '{"title":"Prepare slides","description":"Quarterly review","deadline":"2027-01-10T18:00:00","tags":["work","urgent"]}'

# T-2: future task, appears on the list from its start date
curl -X POST localhost:8888/tasks -H 'X-User-Id: alice' -H 'Content-Type: application/json' \
  -d '{"title":"File taxes","startDate":"2027-03-01T09:00:00","deadline":"2027-03-31T18:00:00","tags":["finance"]}'

# T-3: task without a deadline
curl -X POST localhost:8888/tasks -H 'X-User-Id: alice' -H 'Content-Type: application/json' \
  -d '{"title":"Read a book","tags":["personal"]}'

# T-4: task for another user
curl -X POST localhost:8888/tasks -H 'X-User-Id: bob' -H 'Content-Type: application/json' \
  -d '{"title":"Fix login bug","deadline":"2027-01-05T12:00:00","tags":["work"]}'
```

### Get and list tasks

```bash
curl localhost:8888/tasks/T-1 -H 'X-User-Id: alice'

# current tasks, sorted by deadline (default)
curl localhost:8888/tasks -H 'X-User-Id: alice'

# include future tasks
curl 'localhost:8888/tasks?visibility=INCLUDE_SCHEDULED' -H 'X-User-Id: alice'

# only future tasks
curl 'localhost:8888/tasks?visibility=SCHEDULED_ONLY' -H 'X-User-Id: alice'

# filter by tag, sort by title descending
curl 'localhost:8888/tasks?tags=work,personal&sortBy=TITLE&order=DESC' -H 'X-User-Id: alice'

# deadline within a range
curl 'localhost:8888/tasks?deadlineFrom=2027-01-01T00:00:00&deadlineTo=2027-02-01T00:00:00' -H 'X-User-Id: alice'

# overdue tasks only
curl 'localhost:8888/tasks?overdueOnly=true' -H 'X-User-Id: alice'
```

### Modify, complete and remove

```bash
# modify (PUT replaces all editable fields)
curl -X PUT localhost:8888/tasks/T-1 -H 'X-User-Id: alice' -H 'Content-Type: application/json' \
  -d '{"title":"Prepare final slides","deadline":"2027-01-12T18:00:00","tags":["work"]}'

# complete
curl -X POST localhost:8888/tasks/T-1/complete -H 'X-User-Id: alice'

# complete through modify
curl -X PUT localhost:8888/tasks/T-4 -H 'X-User-Id: bob' -H 'Content-Type: application/json' \
  -d '{"title":"Fix login bug","status":"COMPLETED"}'

# remove
curl -X DELETE localhost:8888/tasks/T-3 -H 'X-User-Id: alice'
```

### Activity log and statistics

```bash
curl localhost:8888/activity-log -H 'X-User-Id: alice'
curl 'localhost:8888/activity-log?from=2026-01-01T00:00:00&to=2028-01-01T00:00:00' -H 'X-User-Id: alice'

curl localhost:8888/statistics -H 'X-User-Id: alice'
curl 'localhost:8888/statistics?from=2026-01-01T00:00:00&to=2028-01-01T00:00:00' -H 'X-User-Id: alice'
```

### Error cases

```bash
# 400: missing X-User-Id header
curl localhost:8888/tasks

# 404: another user's task
curl localhost:8888/tasks/T-2 -H 'X-User-Id: bob'

# 404: completed task is no longer on the list
curl localhost:8888/tasks/T-1 -H 'X-User-Id: alice'

# 400: deadline in the past
curl -X POST localhost:8888/tasks -H 'X-User-Id: alice' -H 'Content-Type: application/json' \
  -d '{"title":"Too late","deadline":"2020-01-01T10:00:00"}'

# 400: blank title
curl -X POST localhost:8888/tasks -H 'X-User-Id: alice' -H 'Content-Type: application/json' -d '{"title":" "}'

# 400: end of period before its start
curl 'localhost:8888/statistics?from=2027-02-01T00:00:00&to=2027-01-01T00:00:00' -H 'X-User-Id: alice'

# 409: modify a completed task
curl -X PUT localhost:8888/tasks/T-1 -H 'X-User-Id: alice' -H 'Content-Type: application/json' -d '{"title":"Again"}'
```
