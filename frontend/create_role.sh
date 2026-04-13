#!/bin/bash
TOKEN="eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsImlhdCI6MTc3NTg3NTAxMCwiZXhwIjoxNzc2NDc5ODEwfQ.IvQ70wjw_vWkw5vBkE1JbNAo_4_H0RuNG4718TC4aaNS0bja_iPFdgHVqY8JQRyS2QqwmLY-wOb-SjnnVyZKOA"
curl -s -X POST http://localhost:8080/api/ai-characters \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d @/root/create_char.json
echo ""
echo "验证角色列表:"
curl -s http://localhost:8080/api/ai-characters \
  -H "Authorization: Bearer $TOKEN" | grep -o '"name":"[^"]*"' | head -10
