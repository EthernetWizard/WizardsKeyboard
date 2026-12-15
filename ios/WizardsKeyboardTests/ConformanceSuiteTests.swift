import XCTest
@testable import WizardsKeyboardApp

final class ConformanceSuiteTests: XCTestCase {
    func testReplaySharedConformanceFixtures() throws {
        let bundle = Bundle(for: type(of: self))
        guard let layoutURL = bundle.url(forResource: "layouts", withExtension: "json"),
              let fixtureURL = bundle.url(forResource: "conformance_suite", withExtension: "json") else {
            XCTFail("Missing shared JSON resources in test bundle")
            return
        }

        let layoutsBundle = try JSONDecoder().decode(LayoutsBundle.self, from: Data(contentsOf: layoutURL))
        let layouts = Dictionary(uniqueKeysWithValues: layoutsBundle.layouts.map { ($0.id, $0) })

        let raw = try JSONSerialization.jsonObject(with: Data(contentsOf: fixtureURL)) as? [String: Any]
        let cases = raw?["cases"] as? [[String: Any]] ?? []
        XCTAssertFalse(cases.isEmpty)

        for c in cases {
            let caseId = c["id"] as! String
            let layoutId = c["layout"] as! String
            let layout = try XCTUnwrap(layouts[layoutId], "Missing layout \(layoutId)")
            let engine = KeyboardEngine()
            var outputs: [OutputAction] = []

            for ev in (c["events"] as! [[String: Any]]) {
                let type = ev["type"] as! String
                switch type {
                case "tap":
                    let key = try XCTUnwrap(layout.keysById[ev["keyId"] as! String])
                    outputs.append(contentsOf: engine.onTap(key: key))
                case "down":
                    let key = try XCTUnwrap(layout.keysById[ev["keyId"] as! String])
                    engine.onPointerDown(pointerId: ev["pointerId"] as! Int, key: key)
                case "up":
                    let key = try XCTUnwrap(layout.keysById[ev["keyId"] as! String])
                    outputs.append(contentsOf: engine.onPointerUp(pointerId: ev["pointerId"] as! Int, key: key))
                case "long_press":
                    let key = try XCTUnwrap(layout.keysById[ev["keyId"] as! String])
                    outputs.append(contentsOf: engine.onLongPress(pointerId: ev["pointerId"] as! Int, key: key))
                case "focus_lost":
                    engine.onFocusLost()
                default:
                    XCTFail("Unknown event type \(type)")
                }
            }

            let expected = c["expectedOutputs"] as! [[String: Any]]
            XCTAssertEqual(expected.count, outputs.count, caseId)
            for (action, fields) in zip(outputs, expected) {
                switch fields["type"] as? String {
                case "commit_text":
                    XCTAssertEqual(action, .commitText(try XCTUnwrap(fields["text"] as? String)), caseId)
                case "key_event":
                    XCTAssertEqual(action, .keyEvent(key: try XCTUnwrap(fields["key"] as? String),
                        ctrl: fields["ctrl"] as? Bool ?? false, alt: fields["alt"] as? Bool ?? false,
                        shift: fields["shift"] as? Bool ?? false, superKey: fields["super"] as? Bool ?? false), caseId)
                default: XCTFail("Unknown fixture action in " + caseId)
                }
            }
            for (name, value) in c["expectedModifiers"] as? [String: String] ?? [:] {
                let modifier = try XCTUnwrap(ModifierKey(rawValue: "MOD_" + name.uppercased()))
                XCTAssertEqual(engine.snapshot().state(of: modifier).rawValue, value, caseId)
            }
        }
    }
}
