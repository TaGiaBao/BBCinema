@echo off
rem Backs up the BBCinema database into the "backups" folder and keeps the last 14 days.
rem   H2 (run.bat)       : data\bbcinema.mv.db -> backups\h2-<time>.zip   (works while the app is running)
rem   MySQL in Docker    : container bbcinema-local-mysql-1 -> backups\mysql-<time>.sql
rem   MySQL on this PC   : mysqldump on PATH, account DB_USERNAME / DB_PASSWORD (default root, no password)
rem
rem Run it every night with Windows Task Scheduler (cmd, one line):
rem   schtasks /create /tn "BBCinema backup" /tr "D:\bbcinema\scripts\backup-db.cmd" /sc daily /st 23:30
rem
rem Restore H2   : stop the app, unzip backups\h2-<time>.zip, empty the data folder, then
rem   java -cp "%USERPROFILE%\.m2\repository\com\h2database\h2\2.3.232\h2-2.3.232.jar" org.h2.tools.RunScript -url "jdbc:h2:file:./data/bbcinema;MODE=MySQL;DATABASE_TO_LOWER=TRUE" -user sa -script h2-<time>.sql
rem Restore MySQL: mysql -u root -p bbcinema < backups\mysql-<time>.sql

setlocal
cd /d "%~dp0.."
if not exist backups mkdir backups
for /f %%t in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"') do set STAMP=%%t
set KEEP_DAYS=14
set DONE=0

rem ---- H2 ----
if exist data\bbcinema.mv.db (
    set "H2_JAR=%USERPROFILE%\.m2\repository\com\h2database\h2\2.3.232\h2-2.3.232.jar"
    call :h2
)

rem ---- MySQL in Docker ----
docker ps --format "{{.Names}}" 2>nul | findstr /x "bbcinema-local-mysql-1" >nul
if not errorlevel 1 call :docker

rem ---- MySQL on this PC ----
if "%DONE%"=="0" (
    where mysqldump >nul 2>nul
    if not errorlevel 1 call :mysql
)

if "%DONE%"=="0" (
    echo [!] Khong tim thay co so du lieu nao de sao luu.
    exit /b 1
)

rem Remove backups older than KEEP_DAYS days.
forfiles /p backups /m *.* /d -%KEEP_DAYS% /c "cmd /c del @path" >nul 2>nul
echo Xong. Cac ban sao luu nam trong thu muc backups\
exit /b 0

:h2
if not exist "%H2_JAR%" (
    echo [!] Chua co thu vien H2 trong %USERPROFILE%\.m2. Chay run.bat mot lan truoc.
    goto :eof
)
rem AUTO_SERVER=TRUE lets this connect to the database the running app holds open.
rem (H2's own COMPRESSION option fails here: DATABASE_TO_LOWER lower-cases the algorithm name, so zip afterwards.)
java -cp "%H2_JAR%" org.h2.tools.Script -url "jdbc:h2:file:./data/bbcinema;MODE=MySQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE" -user sa -script "backups\h2-%STAMP%.sql"
if errorlevel 1 (
    echo [!] Sao luu H2 that bai.
    del "backups\h2-%STAMP%.sql" 2>nul
    goto :eof
)
powershell -NoProfile -Command "Compress-Archive -Path 'backups\h2-%STAMP%.sql' -DestinationPath 'backups\h2-%STAMP%.zip'" && del "backups\h2-%STAMP%.sql"
if exist "backups\h2-%STAMP%.zip" (
    echo Da sao luu H2: backups\h2-%STAMP%.zip
) else (
    echo Da sao luu H2: backups\h2-%STAMP%.sql
)
set DONE=1
goto :eof

:docker
rem The root password is read inside the container, so it never appears here.
docker exec bbcinema-local-mysql-1 sh -c "exec mysqldump -uroot -p\"$MYSQL_ROOT_PASSWORD\" --single-transaction --routines --triggers bbcinema" > "backups\mysql-%STAMP%.sql" 2>nul
if errorlevel 1 (
    echo [!] Sao luu MySQL trong Docker that bai.
    del "backups\mysql-%STAMP%.sql" 2>nul
) else (
    echo Da sao luu MySQL Docker: backups\mysql-%STAMP%.sql
    set DONE=1
)
goto :eof

:mysql
if "%DB_USERNAME%"=="" set DB_USERNAME=root
if "%DB_HOST%"=="" set DB_HOST=localhost
if "%DB_PORT%"=="" set DB_PORT=3306
rem MYSQL_PWD keeps the password off the command line.
set "MYSQL_PWD=%DB_PASSWORD%"
mysqldump -h %DB_HOST% -P %DB_PORT% -u %DB_USERNAME% --single-transaction --routines --triggers bbcinema > "backups\mysql-%STAMP%.sql" 2>nul
if errorlevel 1 (
    echo [!] Sao luu MySQL that bai. Kiem tra DB_USERNAME / DB_PASSWORD.
    del "backups\mysql-%STAMP%.sql" 2>nul
) else (
    echo Da sao luu MySQL: backups\mysql-%STAMP%.sql
    set DONE=1
)
goto :eof
