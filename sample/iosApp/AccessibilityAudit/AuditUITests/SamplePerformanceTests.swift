import XCTest

/// Optional Release simulator probe for hosts without idb. Timing comes from
/// in-app marks. The startup measurement includes process setup under XCTest.
final class SamplePerformanceTests: XCTestCase {
    func testPerformancePage() throws {
        let runs = Int(ProcessInfo.processInfo.environment["GEARUI_PERF_RUNS"] ?? "") ?? 0
        try XCTSkipIf(runs < 1, "Set TEST_RUNNER_GEARUI_PERF_RUNS to enable the performance probe")
        continueAfterFailure = false
        let app = XCUIApplication(bundleIdentifier: "com.gearui.kit.sample")
        app.launchArguments = ["-theme", "light", "-lang", "zh-Hans"]
        func find(_ prefix: String, timeout: TimeInterval = 15) -> XCUIElement {
            let result = app.descendants(matching: .any)
                .matching(NSPredicate(format: "label BEGINSWITH %@", prefix)).firstMatch
            XCTAssertTrue(result.waitForExistence(timeout: timeout), prefix)
            return result
        }
        // simctl starts the app before the test runner. Never relaunch it
        // here: that would include XCTest setup in process-to-page timing.
        let attach = ProcessInfo.processInfo.environment["GEARUI_ATTACH"] == "1"
        for _ in 0..<runs {
            if attach {
                XCTAssertEqual(runs, 1)
                XCTAssertNotEqual(app.state, .notRunning)
                app.activate()
            } else {
                app.terminate()
                app.launch()
            }
            let search = app.textFields.firstMatch
            XCTAssertTrue(search.waitForExistence(timeout: 20))
            search.tap()
            search.typeText("Performance")
            find("Performance,").tap()
            let startup = find("PERF startup page=")
            print("GEARUI|\(startup.label)")
        }

        if attach { return }
        find("运行主题切换测试").tap()
        let theme = find("PERF theme n=20 ", timeout: 60)
        print("GEARUI|\(theme.label)")
        let screen = app.frame
        func point(_ x: CGFloat, _ y: CGFloat) -> XCUICoordinate {
            app.coordinate(withNormalizedOffset: CGVector(dx: x, dy: y))
        }
        let record = app.buttons["录制 5 秒帧间隔"].firstMatch
        for _ in 0..<12 {
            if record.exists && record.isHittable && record.frame.midY < screen.height * 0.55 { break }
            point(0.04, 0.77).press(forDuration: 0.05, thenDragTo: point(0.04, 0.34),
                                    withVelocity: .slow, thenHoldForDuration: 0.2)
        }
        XCTAssertTrue(record.isHittable)
        let top = record.frame.midY / screen.height + 0.12
        XCTAssertLessThan(top, 0.7)
        let low = point(0.5, 0.91)
        let high = point(0.5, top)
        record.tap()
        let end = ProcessInfo.processInfo.systemUptime + 4.8
        var forward = true
        repeat {
            (forward ? low : high).press(forDuration: 0.05, thenDragTo: forward ? high : low,
                                         withVelocity: .fast, thenHoldForDuration: 0)
            forward.toggle()
        } while ProcessInfo.processInfo.systemUptime < end
        let frames = find("PERF frames n=", timeout: 20)
        XCTAssertTrue(frames.label.contains("p95="))
        print("GEARUI|\(frames.label)")
    }
}
