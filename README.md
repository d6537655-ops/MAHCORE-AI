name: Unpack Zip and Build

on:
  push:
    branches: [ main ]
  workflow_dispatch:

permissions:
  contents: write

jobs:
  unpack:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Unpack ZIP archive
        run: |
          if [ -f "MATHCORE_AI_Animations.zip" ]; then
            unzip -o MATHCORE_AI_Animations.zip -d ./unpacked
            rm MATHCORE_AI_Animations.zip
            cp -r ./unpacked/* . || true
            rm -rf ./unpacked
          else
            echo "Архив не найден, пропускаем распаковку"
          fi

      - name: Commit unpacked files
        run: |
          git config --local user.email "github-actions[bot]@users.noreply.github.com"
          git config --local user.name "github-actions[bot]"
          git add .
          git diff --quiet && git diff --staged --quiet || git commit -m "Auto-unpack MATHCORE_AI_Animations.zip"
          git push
          
