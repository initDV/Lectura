cmake_minimum_required(VERSION 3.24)
project(LecturaLinux VERSION 1.2.1 LANGUAGES C CXX)
# Révision du paquet (1.2.1-2…) : une par pré-version publiée, affichée dans « À propos ».
file(STRINGS "${CMAKE_CURRENT_SOURCE_DIR}/PACKAGE_REVISION" LECTURA_REVISION LIMIT_COUNT 1 REGEX "^[0-9]+$")
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS "${CMAKE_CURRENT_SOURCE_DIR}/PACKAGE_REVISION")

include(CTest)
include(FetchContent)
include(GNUInstallDirs)
find_package(Threads REQUIRED)
find_package(ZLIB REQUIRED)
find_package(BZip2 REQUIRED)
find_package(PkgConfig REQUIRED)
pkg_check_modules(SVG REQUIRED IMPORTED_TARGET librsvg-2.0>=2.46 cairo)
find_package(Qt6 6.4 REQUIRED COMPONENTS Widgets Multimedia Concurrent Network)
find_program(NODE_EXECUTABLE node REQUIRED)

# The interpreter links only its pure ECMAScript core. Do not include quickjs-libc
# (no filesystem, networking, console or system modules), CLI or test runners.
FetchContent_Declare(quickjs
  URL https://codeload.github.com/quickjs-ng/quickjs/tar.gz/d7215b0ad3fc2c562e8317fd9bca058fd4863804 # v0.18.0
  URL_HASH SHA256=a49defe70cbcae9226d9fac025af116e87ebae2440dcff1ca3c80b79e1cdef0b
  SOURCE_SUBDIR no-cmake-project)
FetchContent_MakeAvailable(quickjs)
add_library(lectura-qjs STATIC
  "${quickjs_SOURCE_DIR}/quickjs.c" "${quickjs_SOURCE_DIR}/dtoa.c"
  "${quickjs_SOURCE_DIR}/libregexp.c" "${quickjs_SOURCE_DIR}/libunicode.c")
target_compile_definitions(lectura-qjs PRIVATE _GNU_SOURCE)
target_include_directories(lectura-qjs SYSTEM PUBLIC "${quickjs_SOURCE_DIR}")
target_link_libraries(lectura-qjs PUBLIC Threads::Threads m)
set_target_properties(lectura-qjs PROPERTIES C_STANDARD 11 POSITION_INDEPENDENT_CODE YES)

include(voice/onnx-runtime.cmake)
set(ASSETS "${CMAKE_CURRENT_BINARY_DIR}/assets")
get_filename_component(ORT_NAME "${ORT_LIBRARY}" NAME)
add_custom_target(lectura-assets ALL
  COMMAND "${NODE_EXECUTABLE}" "${CMAKE_CURRENT_SOURCE_DIR}/assets.mjs" "${ASSETS}"
  COMMAND "${CMAKE_COMMAND}" -E copy_if_different "${CMAKE_CURRENT_SOURCE_DIR}/desktop/theme.qss" "${ASSETS}/theme.qss"
  COMMAND "${CMAKE_COMMAND}" -E copy_if_different "${CMAKE_CURRENT_SOURCE_DIR}/desktop/jetbrains-mono.ttf" "${ASSETS}/jetbrains-mono.ttf"
  COMMAND "${CMAKE_COMMAND}" -E copy_directory "${CMAKE_CURRENT_SOURCE_DIR}/desktop/fonts" "${ASSETS}/fonts"
  COMMAND "${CMAKE_COMMAND}" -E make_directory "${ASSETS}/data"
  COMMAND "${CMAKE_COMMAND}" -E copy_if_different "${CMAKE_CURRENT_SOURCE_DIR}/../data/sentiments_fr.json" "${ASSETS}/data/sentiments_fr.json"
  COMMAND "${CMAKE_COMMAND}" -E make_directory "${ASSETS}/native"
  COMMAND "${CMAKE_COMMAND}" -E copy_if_different "${ORT_CACHE}/${ORT_LIBRARY}" "${ASSETS}/native/${ORT_NAME}"
  BYPRODUCTS "${ASSETS}/data/sentiments_fr.json" "${ASSETS}/motion.js" "${ASSETS}/siwis.js" "${ASSETS}/theme.qss" "${ASSETS}/jetbrains-mono.ttf" "${ASSETS}/native/${ORT_NAME}"
  COMMENT "Préparer le catalogue partagé et les animations"
  VERBATIM)

add_library(lectura-core STATIC src/about_dialog.cpp src/cerveau.cpp src/cerveau_e5.cpp src/cerveau_client.cpp src/atlas_fingerprint.cpp src/atlas.cpp src/hd_voices.cpp src/kokoro.cpp src/atlas_dialog.cpp src/atlas_packs.cpp src/draft.cpp src/tutorial_dialog.cpp src/holo_plan.cpp src/holo_show.cpp src/holo_catalog.cpp src/holo_panel.cpp src/zipread.cpp src/journal.cpp src/library_core.cpp src/library_dialog.cpp src/media_dialog.cpp src/mp3.cpp src/release.cpp src/reading.cpp src/updater.cpp src/model.cpp src/model_download.cpp src/siwis.cpp src/stage.cpp src/subtitles.cpp src/transport.cpp src/video.cpp src/window.cpp)
set_target_properties(lectura-core PROPERTIES AUTOMOC ON POSITION_INDEPENDENT_CODE YES)
target_compile_features(lectura-core PUBLIC cxx_std_17)
target_compile_options(lectura-core PRIVATE -Wall -Wextra -Wformat=2)
target_compile_definitions(lectura-core PUBLIC QT_NO_KEYWORDS PRIVATE LECTURA_ORT_NAME="${ORT_NAME}" LECTURA_LIBDIR="${CMAKE_INSTALL_LIBDIR}" LECTURA_VERSION="${PROJECT_VERSION}" LECTURA_REVISION="${LECTURA_REVISION}")
target_include_directories(lectura-core SYSTEM PRIVATE "${ort_headers_SOURCE_DIR}")
target_include_directories(lectura-core PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}/src")
target_link_libraries(lectura-core PUBLIC Qt6::Widgets Qt6::Multimedia Qt6::Concurrent Qt6::Network PRIVATE PkgConfig::SVG lectura-qjs ZLIB::ZLIB BZip2::BZip2)

add_executable(lectura src/main.cpp)
target_compile_definitions(lectura PRIVATE LECTURA_VERSION="${PROJECT_VERSION}" LECTURA_SHARE="${CMAKE_INSTALL_DATADIR}/lectura")
target_link_libraries(lectura PRIVATE lectura-core)
add_dependencies(lectura lectura-assets)

if(BUILD_TESTING)
  find_package(Qt6 REQUIRED COMPONENTS Test)
  add_executable(lectura-tests tests/checks.cpp)
  set_target_properties(lectura-tests PROPERTIES AUTOMOC ON)
  target_compile_definitions(lectura-tests PRIVATE LECTURA_TEST_ASSETS="${ASSETS}"
    LECTURA_TEST_FIXTURES="${CMAKE_CURRENT_SOURCE_DIR}/../tests/fixtures/lectura")
  target_link_libraries(lectura-tests PRIVATE lectura-core Qt6::Test BZip2::BZip2)
  add_dependencies(lectura-tests lectura-assets)
  add_test(NAME linux-desktop COMMAND lectura-tests)
  set_tests_properties(linux-desktop PROPERTIES TIMEOUT 120)
  # Pré-planificateur des hologrammes : mêmes assertions que HoloPreplannerCheck (Android), mêmes fichiers.
  get_filename_component(LECTURA_REPO_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/.." ABSOLUTE)
  add_executable(lectura-holo-tests tests/holo_checks.cpp)
  target_compile_definitions(lectura-holo-tests PRIVATE LECTURA_TEST_REPO="${LECTURA_REPO_ROOT}")
  target_link_libraries(lectura-holo-tests PRIVATE lectura-core ZLIB::ZLIB)
  add_test(NAME holo-planner COMMAND lectura-holo-tests)
  set_tests_properties(holo-planner PROPERTIES TIMEOUT 120)
  # Logique sans Qt : bibliothèque de projets (recherche, tri, noms), sous-titres SRT/VTT, choix par phrase (SHA-256, perceptron, carnet).
  add_executable(lectura-pure-tests tests/pure_checks.cpp src/journal.cpp src/library_core.cpp src/subtitles.cpp src/processeur_core.cpp)
  target_include_directories(lectura-pure-tests PRIVATE src)
  target_compile_features(lectura-pure-tests PRIVATE cxx_std_17)
  target_compile_options(lectura-pure-tests PRIVATE -Wall -Wextra)
  add_test(NAME linux-pure COMMAND lectura-pure-tests)
  set_tests_properties(linux-pure PROPERTIES TIMEOUT 60)
endif()

install(TARGETS lectura RUNTIME DESTINATION "${CMAKE_INSTALL_BINDIR}")
install(DIRECTORY "${ASSETS}/" DESTINATION "${CMAKE_INSTALL_DATADIR}/lectura" PATTERN "native" EXCLUDE)
install(FILES "${ORT_CACHE}/${ORT_LIBRARY}" DESTINATION "${CMAKE_INSTALL_LIBDIR}/lectura")
install(FILES "${ORT_CACHE}/onnxruntime/LICENSE" DESTINATION "${CMAKE_INSTALL_DATADIR}/doc/lectura" RENAME ONNX-Runtime-LICENSE.txt)
install(FILES "${ORT_CACHE}/onnxruntime/ThirdPartyNotices.txt" DESTINATION "${CMAKE_INSTALL_DATADIR}/doc/lectura" RENAME ONNX-Runtime-ThirdPartyNotices.txt)
install(FILES voice/Siwis-LICENCE.md DESTINATION "${CMAKE_INSTALL_DATADIR}/doc/lectura")
install(FILES ../fonts/OFL-JetBrainsMono.txt DESTINATION "${CMAKE_INSTALL_DATADIR}/doc/lectura")
install(FILES desktop/io.github.initdv.Lectura.desktop DESTINATION "${CMAKE_INSTALL_DATADIR}/applications")
install(FILES desktop/io.github.initdv.Lectura.xml DESTINATION "${CMAKE_INSTALL_DATADIR}/mime/packages")
install(FILES ../icons/192.png DESTINATION "${CMAKE_INSTALL_DATADIR}/icons/hicolor/192x192/apps" RENAME io.github.initdv.Lectura.png)
install(FILES ../LICENSE DESTINATION "${CMAKE_INSTALL_DATADIR}/doc/lectura" RENAME copyright)
install(FILES README.md desktop/QuickJS-NG-LICENSE.txt DESTINATION "${CMAKE_INSTALL_DATADIR}/doc/lectura")
