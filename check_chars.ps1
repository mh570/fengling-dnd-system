# 获取角色列表
$headers = @{
    Authorization = "Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsImlhdCI6MTc3NjI2ODk5NCwiZXhwIjoxNzc2ODczNzk0fQ.xJgV7o4BkQKz8WsTLQs2i5hVIegDusiDK6DMgRWIJN0DSqfg7-4RrfrGgTUkoOvOGA9pYHGEDDigf69tAX4YNw"
}
$response = Invoke-RestMethod -Uri "http://localhost:8080/api/ai-characters" -Method GET -Headers $headers -TimeoutSec 10
$response.data | ConvertTo-Json -Depth 5
