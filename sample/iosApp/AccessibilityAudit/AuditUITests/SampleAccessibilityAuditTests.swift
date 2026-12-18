import XCTest

/// Runs Apple's accessibility audit on every sample page, light and dark.
///
/// Pages come from `TEST_RUNNER_GEARUI_ROUTES` as comma-separated `route=Title|Heading`
/// entries (the NavBar's English name, or the Chinese heading of a page without one),
/// which scripts/acceptance/ios_accessibility_audit.sh fills from the component
/// registry. A page is audited only once its NavBar title is on screen; otherwise it
/// is reported as `AUDITPAGE|route|theme|NOT_READY` and the run fails.
/// Every issue is printed as one `AUDIT|route|theme|type|element|description` line
/// and the test fails at the end if any page had one, so a single run reports all.
/// Dynamic Type is audited separately (gate D3) and excluded here.
final class SampleAccessibilityAuditTests: XCTestCase {
    func testBottomNavPicker() {
        let app = launchSample(route: "bottom-navbar")
        let trigger = app.descendants(matching: .any)["选择城市"].firstMatch
        let title = app.staticTexts["城市选择器"].firstMatch
        XCTAssertTrue(trigger.waitForExistence(timeout: 15))
        trigger.tap()
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        XCTAssertTrue(trigger.waitForNonExistence(timeout: 5))
        app.descendants(matching: .any)["深圳"].firstMatch.tap()
        app.descendants(matching: .any)["取消"].firstMatch.tap()
        XCTAssertTrue(trigger.waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["当前城市：广州"].exists)
        XCTAssertTrue(app.staticTexts["确认：0，关闭：1"].exists)

        trigger.tap()
        XCTAssertTrue(title.waitForExistence(timeout: 8))
        app.descendants(matching: .any)["深圳"].firstMatch.tap()
        app.descendants(matching: .any)["确定"].firstMatch.tap()
        XCTAssertTrue(trigger.waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["当前城市：深圳"].exists)
        XCTAssertTrue(app.staticTexts["确认：1，关闭：1"].exists)
    }

    func testDirtyEditor() {
        let app = launchSample(route: "navigator-v1-demo")
        let controls = app.descendants(matching: .any)
        let open = controls["push dirty_editor"].firstMatch
        XCTAssertTrue(open.waitForExistence(timeout: 15))
        open.tap()
        let field = app.textFields.firstMatch
        XCTAssertTrue(field.waitForExistence(timeout: 8))
        field.tap()
        field.typeText("abc")
        XCTAssertTrue(app.keyboards.firstMatch.waitForExistence(timeout: 5))
        let back = controls["尝试返回"].firstMatch
        back.tap()
        let resume = controls["继续编辑"].firstMatch
        XCTAssertTrue(resume.waitForExistence(timeout: 5))
        XCTAssertTrue(app.keyboards.firstMatch.waitForNonExistence(timeout: 5))
        XCTAssertTrue(controls["放弃编辑？"].firstMatch.exists)
        XCTAssertTrue(controls["放弃并返回"].firstMatch.isHittable)
        XCTAssertTrue(resume.isHittable)
        XCTAssertFalse(field.exists, "Draft remains exposed behind the confirmation")
        XCTAssertFalse(back.exists)
        resume.tap()
        XCTAssertTrue(resume.waitForNonExistence(timeout: 5))
        XCTAssertTrue(back.waitForExistence(timeout: 5))
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        XCTAssertEqual(field.value as? String, "abc")
        field.tap()
        field.typeText("d")
        XCTAssertEqual(field.value as? String, "abcd")
        XCUIDevice.shared.press(.home)
        app.activate()
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        XCTAssertEqual(field.value as? String, "abcd")
        back.tap()
        let discard = controls["放弃并返回"].firstMatch
        XCTAssertTrue(discard.waitForExistence(timeout: 5))
        discard.tap()
        XCTAssertTrue(open.waitForExistence(timeout: 5))
        XCTAssertTrue(field.waitForNonExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts.matching(identifier: "removed dirty_editor#1").count, 1)
    }

    func testDialogInputAndDismiss() {
        let app = launchSample(route: "dialog")
        let trigger = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", "表单对话框")).firstMatch
        XCTAssertTrue(trigger.waitForExistence(timeout: 15))
        trigger.tap()
        let field = app.textFields.firstMatch
        XCTAssertTrue(field.waitForExistence(timeout: 8))
        field.tap()
        field.typeText("abc")
        let keyboard = app.keyboards.firstMatch
        XCTAssertTrue(keyboard.waitForExistence(timeout: 5))
        let confirm = app.descendants(matching: .any)["确定"].firstMatch
        XCTAssertTrue(confirm.isHittable)
        confirm.tap()
        XCTAssertTrue(app.staticTexts["已重命名"].firstMatch.waitForExistence(timeout: 8))
        XCTAssertTrue(keyboard.waitForNonExistence(timeout: 5))
    }

    private func launchSample(route: String) -> XCUIApplication {
        let app = XCUIApplication(bundleIdentifier: "com.gearui.kit.sample")
        app.launchArguments = ["-route", route, "-theme", "light"]
        app.launch()
        return app
    }

    func testEveryPage() throws {
        let routes: [(String, String)] = (ProcessInfo.processInfo.environment["GEARUI_ROUTES"] ?? "")
            .split(separator: ",").compactMap { pair in
                let parts = pair.split(separator: "=", maxSplits: 1).map(String.init)
                return parts.count == 2 ? (parts[0], parts[1]) : nil
            }
        XCTAssertFalse(routes.isEmpty, "no routes given")
        let themes = (ProcessInfo.processInfo.environment["GEARUI_THEMES"] ?? "light,dark")
            .split(separator: ",").map(String.init)
        var failures = 0
        var notReady = 0
        for (route, title) in routes {
            for theme in themes {
                let app = XCUIApplication(bundleIdentifier: "com.gearui.kit.sample")
                app.launchArguments = ["-route", route, "-theme", theme]
                app.launch()
                guard app.wait(for: .runningForeground, timeout: 10),
                      waitForAny(app, title.split(separator: "|").map(String.init), timeout: 20) else {
                    print("AUDITPAGE|\(route)|\(theme)|NOT_READY")
                    notReady += 1
                    app.terminate()
                    continue
                }
                sleep(1) // entry animations
                var issues = 0
                try app.performAccessibilityAudit(for: XCUIAccessibilityAuditType.all.subtracting(.dynamicType)) { issue in
                    let element = issue.element.map { "\($0.elementType.rawValue):\($0.label)@y\(Int($0.frame.minY))" } ?? "-"
                    print("AUDIT|\(route)|\(theme)|\(issue.auditType.rawValue)|\(element)|\(issue.compactDescription)")
                    issues += 1
                    return true // collect, do not fail per issue
                }
                print("AUDITPAGE|\(route)|\(theme)|\(issues)")
                failures += issues
                app.terminate()
            }
        }
        XCTAssertEqual(notReady, 0, "pages that never rendered; see NOT_READY lines")
        XCTAssertEqual(failures, 0, "accessibility issues found; see AUDIT lines")
    }

    private func waitForAny(_ app: XCUIApplication, _ titles: [String], timeout: TimeInterval) -> Bool {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            if titles.contains(where: { app.staticTexts[$0].firstMatch.exists }) { return true }
            usleep(300_000)
        }
        return false
    }
}
