import XCTest
@testable import BrewOS

final class ProfileNameValidatorTests: XCTestCase {
    func testTrimsWhitespace() {
        XCTAssertEqual(ProfileNameValidator.validate("  Thomas \n"), .success("Thomas"))
    }

    func testRejectsEmptyAndBlank() {
        XCTAssertEqual(ProfileNameValidator.validate(""), .failure(.empty))
        XCTAssertEqual(ProfileNameValidator.validate("   "), .failure(.empty))
    }

    func testRejectsTooLong() {
        let long = String(repeating: "a", count: ProfileNameValidator.maxLength + 1)
        XCTAssertEqual(ProfileNameValidator.validate(long), .failure(.tooLong(max: ProfileNameValidator.maxLength)))
        let limit = String(repeating: "a", count: ProfileNameValidator.maxLength)
        XCTAssertEqual(ProfileNameValidator.validate(limit), .success(limit))
    }
}
