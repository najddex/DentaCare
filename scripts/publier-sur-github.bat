@echo off
REM Publie DentaCare (main + une branche par membre) sur un depot GitHub VIDE.
REM Usage : scripts\publier-sur-github.bat https://github.com/COMPTE/dentacare.git
if "%1"=="" (echo Usage : %0 URL_DU_DEPOT & exit /b 1)
git remote remove origin 2>nul
git remote add origin %1
git push -u origin main najdine youssef rym ilyass mohamed ahmed-youness
