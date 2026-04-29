#!/usr/bin/env python3
"""
Convert OWASP ZAP JSON report to SonarQube Generic Issue Format.

Usage:
  python3 scripts/zap-to-sonar.py \
    --input zap-reports/zap-report.json \
    --output zap-reports/sonar-issues.json \
    --base-dir api-gateway/src/main/java

The output file can then be imported into a SonarQube project via:
  mvn sonar:sonar -Dsonar.externalIssuesReportPaths=../../zap-reports/sonar-issues.json
"""

import argparse
import json
import sys

# ZAP risk codes: 0=Informational, 1=Low, 2=Medium, 3=High
_RISK_TO_SEVERITY = {
    "3": "CRITICAL",
    "2": "MAJOR",
    "1": "MINOR",
    "0": "INFO",
}

_RISK_TO_TYPE = {
    "3": "VULNERABILITY",
    "2": "VULNERABILITY",
    "1": "VULNERABILITY",
    "0": "CODE_SMELL",
}


def convert(zap_path: str, sonar_path: str, base_dir: str) -> int:
    with open(zap_path, encoding="utf-8") as f:
        zap = json.load(f)

    issues = []
    site = zap.get("site", [])
    if isinstance(site, dict):
        site = [site]

    for s in site:
        for alert in s.get("alerts", []):
            risk = str(alert.get("riskcode", "0"))
            severity = _RISK_TO_SEVERITY.get(risk, "MINOR")
            issue_type = _RISK_TO_TYPE.get(risk, "VULNERABILITY")
            name = alert.get("alert", "ZAP Finding")
            description = alert.get("desc", "")
            solution = alert.get("solution", "")
            message = f"{name}. {description} Solution: {solution}".strip()

            # Use the first affected URL as a file path approximation.
            # ZAP findings are HTTP-level; we pin them to a sentinel file
            # so SonarQube can display them under the api-gateway project.
            sentinel_file = f"{base_dir}/ApiGatewayApplication.java"

            issues.append(
                {
                    "engineId": "owasp-zap",
                    "ruleId": alert.get("pluginid", "ZAP-0"),
                    "severity": severity,
                    "type": issue_type,
                    "primaryLocation": {
                        "message": message[:4000],
                        "filePath": sentinel_file,
                        "textRange": {"startLine": 1},
                    },
                }
            )

    output = {"issues": issues}
    with open(sonar_path, "w", encoding="utf-8") as f:
        json.dump(output, f, indent=2)

    print(f"Converted {len(issues)} ZAP alerts → {sonar_path}", file=sys.stderr)
    return len(issues)


def main() -> None:
    parser = argparse.ArgumentParser(description="ZAP JSON → SonarQube Generic Issues")
    parser.add_argument("--input", default="zap-reports/zap-report.json")
    parser.add_argument("--output", default="zap-reports/sonar-issues.json")
    parser.add_argument(
        "--base-dir",
        default="api-gateway/src/main/java/com/ecommerce/apigateway",
        help="Source directory prefix used as file path in SonarQube issues",
    )
    args = parser.parse_args()
    convert(args.input, args.output, args.base_dir)


if __name__ == "__main__":
    main()
