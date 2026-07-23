# SDK — Setup & Usage

## Install

```bash
# add your install command here
```

## Usage

```python
# example — update with your actual interface
client = GamePlatformClient(base_url)
client.login(username, password)
client.submitScore(game_id, score)
client.getLeaderboard(game_id)
```

## What it covers

- Authentication (`login`)
- Submit a score (`submitScore`)
- Read the leaderboard (`getLeaderboard`)
