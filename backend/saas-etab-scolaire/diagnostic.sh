#!/bin/bash
echo "=== Diagnostic JaCoCo ==="
echo "1. Position actuelle :"
pwd
echo ""

echo "2. Recherche de tests :"
find . -name "*Test.java"
echo ""

echo "3. Exécution des tests :"
mvn clean test
echo ""

echo "4. Recherche de jacoco.exec :"
find . -name "jacoco.exec"
echo ""

echo "5. Recherche de rapports HTML :"
find . -name "*.html" | grep -i jacoco
echo ""

echo "6. Structure target :"
ls -la */target/site/ 2>/dev/null