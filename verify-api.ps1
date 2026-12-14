param([switch]$CheckPersistence, [string]$BaseUrl = 'http://localhost:8080')
$ErrorActionPreference = 'Stop'
$stateFile = Join-Path $PSScriptRoot 'devconnect-data/verification.json'
$script:passed = 0
function Assert-True($condition, $message) {
    if (-not $condition) { throw "FAILED: $message" }
    $script:passed++
    Write-Host "PASS: $message"
}
function Api($method, $path, $expected, $body = $null) {
    $params = @{ Uri = "$BaseUrl$path"; Method = $method; UseBasicParsing = $true; ErrorAction = 'Stop' }
    if ($null -ne $body) { $params.ContentType = 'application/json'; $params.Body = ConvertTo-Json -InputObject $body -Depth 10 -Compress }
    $response = $null
    try { $response = Invoke-WebRequest @params; $actual = [int]$response.StatusCode }
    catch { if ($null -eq $_.Exception.Response) { throw }; $actual = [int]$_.Exception.Response.StatusCode }
    Assert-True ($actual -eq $expected) "$method $path returns $expected (actual $actual)"
    if ($null -ne $response -and $response.Content -and $path -ne '/health') { $parsed = ConvertFrom-Json -InputObject $response.Content; foreach ($item in $parsed) { Write-Output $item } }
}
$d = '/api/v1/developers'; $p = '/api/v1/projects'
Api GET '/health' 200 | Out-Null
if ($CheckPersistence) {
    $saved = Get-Content $stateFile -Raw | ConvertFrom-Json
    $dev = Api GET "$d/$($saved.developerId)" 200
    $proj = Api GET "$p/$($saved.projectId)" 200
    Assert-True ($dev.city -eq 'Bengaluru' -and $proj.status -eq 'COMPLETED') 'Updates survived application restart'
    Write-Host "Persistence verification: $script:passed checks passed."
    return
}
$tag = [guid]::NewGuid().ToString('N').Substring(0,10)
$phone = ([guid]::NewGuid().ToString('N').ToCharArray() | ForEach-Object { [int]$_ % 10 }) -join ''
$skill = "Java-$tag"; $otherSkill = "SQL-$tag"
$devBody = @{name='Demo Developer';email="demo-$tag@example.com";phoneNumber=$phone.Substring(0,10);bio='Backend developer';city='Chennai';yearsOfExperience=2;skills=@($skill)}
$dev = Api POST $d 201 $devBody; $did = $dev.id
Assert-True ($null -ne $did -and $dev.skills -contains $skill -and $dev.createdAt) 'Developer DTO includes generated ID, skill and timestamp'
Api POST $d 409 $devBody | Out-Null
$member = Api POST $d 201 @{name='Demo Member';email="member-$tag@example.com";phoneNumber=$phone.Substring(10,10);bio='Database developer';yearsOfExperience=1;skills=@($otherSkill)}; $mid = $member.id
$read = Api GET "$d/$did" 200
Assert-True ($read.email -eq $devBody.email) 'Developer GET matches persisted record'
$list = @(Api GET $d 200); Assert-True ($list.id -contains $did) 'Developer list includes created record'
$devBody.name = 'Updated Developer'; $devBody.skills = @($skill,$otherSkill)
$updated = Api PUT "$d/$did" 200 $devBody
Assert-True ($updated.id -eq $did -and $updated.name -eq 'Updated Developer' -and $updated.createdAt -eq $dev.createdAt) 'Developer PUT preserves ID and creation time'
$patched = Api PATCH "$d/$did" 200 @{city='Bengaluru';bio=$null}
Assert-True ($patched.city -eq 'Bengaluru' -and $patched.bio -eq $devBody.bio -and $patched.email -eq $devBody.email) 'Developer PATCH preserves omitted and null fields'
$found = @(Api GET "$d/search?skill=$($skill.ToUpperInvariant())" 200)
Assert-True ($found.id -contains $did) 'Developer skill search matches case-insensitively'
$none = @(Api GET "$d/search?skill=missing-$tag" 200); Assert-True ($none.Count -eq 0) 'Developer skill search returns empty list'
Api GET "$d/9223372036854775807" 404 | Out-Null
Api PATCH "$d/$did" 409 @{email=$member.email} | Out-Null
$projectBody = @{title='Demo Project';description='API verification';status='OPEN';ownerId=$did;members=@(@{developerId=$mid;role='CONTRIBUTOR'})}
$proj = Api POST $p 201 $projectBody; $projectId = $proj.id
Assert-True ($proj.ownerId -eq $did -and $proj.members[0].developerId -eq $mid -and $proj.createdAt) 'Project DTO contains owner and bounded member summaries'
$read = Api GET "$p/$projectId" 200; Assert-True ($read.title -eq $projectBody.title) 'Project GET matches created record'
$list = @(Api GET $p 200); Assert-True ($list.id -contains $projectId) 'Project list includes created record'
$projectBody.title = 'Updated Project'; $projectBody.status = 'IN_PROGRESS'; $projectBody.members[0].role = 'MENTOR'
$updated = Api PUT "$p/$projectId" 200 $projectBody
Assert-True ($updated.id -eq $projectId -and $updated.createdAt -eq $proj.createdAt -and $updated.members[0].role -eq 'MENTOR') 'Project PUT preserves ID and creation time and updates member role'
$patched = Api PATCH "$p/$projectId" 200 @{status='COMPLETED';description=$null}
Assert-True ($patched.status -eq 'COMPLETED' -and $patched.description -eq $projectBody.description -and $patched.members[0].developerId -eq $mid) 'Project PATCH preserves omitted and null fields'
foreach ($s in @($skill,$otherSkill)) { $found = @(Api GET "$p/search?skill=$s" 200); Assert-True (@($found | Where-Object id -eq $projectId).Count -eq 1) "Project skill search matches $s without duplicates" }
$none = @(Api GET "$p/search?skill=missing-$tag" 200); Assert-True ($none.Count -eq 0) 'Project skill search returns empty list'
foreach ($id in @($did,$mid)) { $found = @(Api GET "$p/developer/$id" 200); Assert-True ($found.id -contains $projectId) "Project lookup includes developer $id" }
Api GET "$p/9223372036854775807" 404 | Out-Null
Api GET "$p/developer/9223372036854775807" 404 | Out-Null
Api POST $p 404 @{title='Invalid';description='Invalid owner';ownerId=9223372036854775807} | Out-Null
Api PATCH "$p/$projectId" 409 @{members=@(@{developerId=$mid},@{developerId=$mid})} | Out-Null
$clear = Api PATCH "$p/$projectId" 200 @{members=@()}; Assert-True (@($clear.members).Count -eq 0) 'Empty members list removes memberships'
Api PATCH "$p/$projectId" 200 @{members=$projectBody.members} | Out-Null
$restored = Api GET "$p/$projectId" 200; Assert-True ($restored.members[0].developerId -eq $mid) 'Membership can be restored'
New-Item -ItemType Directory -Force (Split-Path $stateFile) | Out-Null
@{developerId=$did;projectId=$projectId} | ConvertTo-Json | Set-Content $stateFile
Write-Host "$script:passed checks passed. Restart the application and run this script with -CheckPersistence."
