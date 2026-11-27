// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "BrewCore",
    platforms: [
        .iOS(.v17),
        .macOS(.v14)   // permet de lancer `swift test` directement sur Mac, sans simulateur
    ],
    products: [
        .library(name: "BrewCore", targets: ["BrewCore"])
    ],
    targets: [
        .target(name: "BrewCore"),
        .testTarget(name: "BrewCoreTests", dependencies: ["BrewCore"])
    ]
)
