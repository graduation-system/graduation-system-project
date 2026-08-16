$content = Get-Content Layout.vue
$newContent = $content -replace "const menus = \[\s*\{ path: '/dashboard', title: '工作台', icon: HomeFilled \}\s*\]", "const menus = []"
$newContent | Set-Content Layout_new.vue
