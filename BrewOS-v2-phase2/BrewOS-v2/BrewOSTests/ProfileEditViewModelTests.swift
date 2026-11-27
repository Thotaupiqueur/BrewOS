import XCTest
import UIKit
@testable import BrewOS

@MainActor
final class ProfileEditViewModelTests: XCTestCase {

    private func makeStore() -> ProfileStore {
        ProfileStore(repository: InMemoryUserProfileRepository())
    }

    func testCannotSaveWithoutChanges() {
        let viewModel = ProfileEditViewModel(store: makeStore())
        XCTAssertFalse(viewModel.hasChanges)
        XCTAssertFalse(viewModel.canSave)
    }

    func testInvalidNameBlocksSave() {
        let store = makeStore()
        let viewModel = ProfileEditViewModel(store: store)
        viewModel.name = "   "
        XCTAssertNotNil(viewModel.nameError)
        XCTAssertFalse(viewModel.canSave)
        XCTAssertFalse(viewModel.save())
        XCTAssertEqual(store.profile.displayName, UserProfile.defaultName)
    }

    func testSaveTrimsAndPersistsName() {
        let store = makeStore()
        let viewModel = ProfileEditViewModel(store: store)
        viewModel.name = "  Thomas  "
        XCTAssertTrue(viewModel.canSave)
        XCTAssertTrue(viewModel.save())
        XCTAssertEqual(store.profile.displayName, "Thomas")
        XCTAssertEqual(viewModel.name, "Thomas")
    }

    func testAvatarRejectsInvalidData() {
        let viewModel = ProfileEditViewModel(store: makeStore())
        XCTAssertFalse(viewModel.setAvatar(from: Data([0x00, 0x01, 0x02])))
        XCTAssertNil(viewModel.avatarJPEG)
        XCTAssertNotNil(viewModel.avatarError)
    }

    func testAvatarIsResizedAndCanBeRemoved() throws {
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: 1_200, height: 600))
        let png = renderer.pngData { context in
            UIColor.orange.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 1_200, height: 600))
        }
        let store = makeStore()
        let viewModel = ProfileEditViewModel(store: store)
        XCTAssertTrue(viewModel.setAvatar(from: png))
        let jpeg = try XCTUnwrap(viewModel.avatarJPEG)
        let image = try XCTUnwrap(UIImage(data: jpeg))
        XCTAssertLessThanOrEqual(max(image.size.width, image.size.height) * image.scale, 512)
        XCTAssertTrue(viewModel.canSave)
        XCTAssertTrue(viewModel.save())
        XCTAssertNotNil(store.profile.avatarJPEG)

        viewModel.removeAvatar()
        XCTAssertTrue(viewModel.save())
        XCTAssertNil(store.profile.avatarJPEG)
    }
}
