{
  description = "Open Tuner Android app";

  inputs.nixpkgs.url = "https://channels.nixos.org/nixos-unstable/nixexprs.tar.zst";

  outputs =
    { nixpkgs, ... }:
    let
      system = "x86_64-linux";
      pkgs = import nixpkgs {
        inherit system;
        config = {
          allowUnfree = true;
          android_sdk.accept_license = true;
        };
      };
      buildTools = "37.0.0";
      android = pkgs.androidenv.composeAndroidPackages {
        platformVersions = [ "37.2" ];
        buildToolsVersions = [ buildTools ];
        includeEmulator = false;
        includeSystemImages = false;
        includeNDK = false;
        includeCmake = false;
      };
      sdk = "${android.androidsdk}/libexec/android-sdk";
    in
    {
      devShells.${system}.default = pkgs.mkShell {
        packages = [
          pkgs.jdk21
          pkgs.gradle_9
          android.androidsdk
        ];
        JAVA_HOME = pkgs.jdk21.home;
        ANDROID_HOME = sdk;
        # The aapt2 that Gradle downloads is not runnable on NixOS.
        GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdk}/build-tools/${buildTools}/aapt2";
        # Gradle refuses to choose if another SDK is set, as on GitHub's machines.
        shellHook = ''
          unset ANDROID_SDK_ROOT
          export PATH="$ANDROID_HOME/build-tools/${buildTools}:$PATH"
        '';
      };
    };
}
