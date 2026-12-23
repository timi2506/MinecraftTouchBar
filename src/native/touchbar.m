#import <Cocoa/Cocoa.h>
#import <math.h>

// -------------------------------------------------------------
// Default Embedded Minecraft Sprites (Raw PNGs)
// Ensures icons ALWAYS render immediately even before Minecraft
// resource manager has loaded.
// -------------------------------------------------------------
static const unsigned char s_default_heart_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x09, 0x00, 0x00, 0x00, 0x09, 0x08, 0x06, 0x00, 0x00, 0x00, 0xe0, 0x91, 0x06,
    0x10, 0x00, 0x00, 0x00, 0x32, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x63, 0x20, 0x09, 0xfc, 0x17,
    0x16, 0xfe, 0x0f, 0xc2, 0xc8, 0x6c, 0x4c, 0x05, 0x27, 0x4e, 0x80, 0x24, 0x30, 0x30, 0xba, 0x29,
    0xf8, 0x15, 0xed, 0xc6, 0xa1, 0x60, 0x37, 0xba, 0x95, 0xbb, 0x09, 0x28, 0x40, 0x28, 0xc4, 0xad,
    0x00, 0x53, 0x21, 0x03, 0x39, 0x00, 0x00, 0xba, 0xd1, 0x48, 0x57, 0x32, 0x44, 0x93, 0x7a, 0x00,
    0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_heart_png_len = 107;

static const unsigned char s_default_food_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x09, 0x00, 0x00, 0x00, 0x09, 0x08, 0x06, 0x00, 0x00, 0x00, 0xe0, 0x91, 0x06,
    0x10, 0x00, 0x00, 0x00, 0x4a, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x63, 0x20, 0x09, 0x5c, 0xd1,
    0xd2, 0xfa, 0xbf, 0x49, 0x42, 0xe2, 0x3f, 0x5e, 0x05, 0xf7, 0x37, 0xf6, 0xff, 0x07, 0xd1, 0x3b,
    0x5a, 0x22, 0xb0, 0x2b, 0x04, 0x9a, 0x00, 0x57, 0x30, 0x37, 0xd7, 0x19, 0xb7, 0xc2, 0x44, 0x1b,
    0xe9, 0xff, 0xd5, 0x81, 0xba, 0x20, 0x45, 0x60, 0x0c, 0x12, 0xc3, 0xa7, 0x10, 0x8c, 0x89, 0xf2,
    0xc8, 0xa3, 0xab, 0xab, 0x88, 0x53, 0xf8, 0xff, 0xfb, 0x9d, 0xff, 0x44, 0x07, 0x0f, 0x00, 0x65,
    0xb5, 0x2e, 0xa1, 0x58, 0x7e, 0x4d, 0x71, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae,
    0x42, 0x60, 0x82
};
static const NSUInteger s_default_food_png_len = 131;

static const unsigned char s_default_armor_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x09, 0x00, 0x00, 0x00, 0x09, 0x08, 0x06, 0x00, 0x00, 0x00, 0xe0, 0x91, 0x06,
    0x10, 0x00, 0x00, 0x00, 0x41, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x63, 0x80, 0x82, 0xff, 0x60,
    0x0c, 0x07, 0x98, 0x62, 0xff, 0x9f, 0x3d, 0xff, 0xf4, 0x7f, 0xc7, 0xce, 0x23, 0x60, 0x41, 0x5c,
    0x62, 0x20, 0x0e, 0x1c, 0xa3, 0xf1, 0x11, 0x8a, 0x32, 0xb3, 0x0a, 0x10, 0x12, 0x08, 0x0c, 0x12,
    0x47, 0xb5, 0x12, 0x21, 0x89, 0x69, 0x0a, 0xf5, 0x15, 0x81, 0xec, 0x47, 0xc7, 0x70, 0x45, 0x28,
    0x0a, 0x61, 0x18, 0x3d, 0x8c, 0x00, 0x6a, 0x3b, 0x8a, 0xe1, 0xe5, 0x7b, 0x12, 0xe4, 0x00, 0x00,
    0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_armor_png_len = 122;

static const unsigned char s_default_chat_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x14, 0x00, 0x00, 0x00, 0x14, 0x08, 0x03, 0x00, 0x00, 0x00, 0xba, 0x57, 0xed,
    0x3f, 0x00, 0x00, 0x00, 0x12, 0x50, 0x4c, 0x54, 0x45, 0x00, 0x00, 0x00, 0x98, 0xd0, 0xe7, 0xc3,
    0xf1, 0xf4, 0xff, 0xff, 0xff, 0x84, 0xbc, 0xd3, 0xa6, 0x9f, 0x9f, 0xf6, 0x5c, 0x25, 0xf3, 0x00,
    0x00, 0x00, 0x01, 0x74, 0x52, 0x4e, 0x53, 0x00, 0x40, 0xe6, 0xd8, 0x66, 0x00, 0x00, 0x00, 0x40,
    0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0xad, 0xce, 0x41, 0x0a, 0x00, 0x20, 0x0c, 0x03, 0xc1, 0x24,
    0x9a, 0xff, 0x7f, 0x59, 0x10, 0xa9, 0x81, 0xde, 0xc4, 0x39, 0x2e, 0x2d, 0x04, 0x3f, 0x50, 0x07,
    0xa3, 0x8d, 0x72, 0xab, 0x46, 0x51, 0xc6, 0xb9, 0x65, 0xcc, 0xcb, 0x97, 0x77, 0xd5, 0xa1, 0x72,
    0x66, 0x1f, 0x6a, 0x56, 0x33, 0xb2, 0xd2, 0x1b, 0x02, 0x69, 0x34, 0xd3, 0xe8, 0x8c, 0x8f, 0x16,
    0x53, 0x36, 0x01, 0x77, 0x3a, 0xd3, 0x67, 0x52, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44,
    0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_chat_png_len = 164;

static const unsigned char s_default_spyglass_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x10, 0x00, 0x00, 0x00, 0x10, 0x08, 0x03, 0x00, 0x00, 0x00, 0x28, 0x2d, 0x0f,
    0x53, 0x00, 0x00, 0x00, 0x2a, 0x50, 0x4c, 0x54, 0x45, 0x00, 0x00, 0x00, 0xff, 0xff, 0xff, 0xf4,
    0xe0, 0x63, 0x68, 0xbd, 0xbd, 0xde, 0x92, 0x3a, 0xbd, 0x6a, 0x28, 0x33, 0x90, 0x90, 0xa8, 0x5f,
    0x58, 0xa0, 0x56, 0x11, 0x7e, 0x3f, 0x39, 0x1e, 0x65, 0x66, 0x55, 0x29, 0x25, 0x53, 0x2b, 0x0b,
    0x33, 0x17, 0x12, 0xdd, 0xb1, 0x07, 0x8b, 0x00, 0x00, 0x00, 0x01, 0x74, 0x52, 0x4e, 0x53, 0x00,
    0x40, 0xe6, 0xd8, 0x66, 0x00, 0x00, 0x00, 0x52, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x7d, 0xc8,
    0x3b, 0x16, 0xc0, 0x20, 0x08, 0x05, 0x51, 0xc2, 0x47, 0x41, 0x7c, 0xfb, 0xdf, 0x6e, 0x4e, 0x9a,
    0x80, 0x8d, 0xd3, 0xdd, 0xa1, 0x4b, 0x6a, 0x76, 0x7a, 0x0d, 0xe9, 0xc7, 0x79, 0xc8, 0xd3, 0x8e,
    0x2b, 0xaf, 0x21, 0xa2, 0xcd, 0xdf, 0x59, 0xff, 0x08, 0x7e, 0x58, 0x99, 0xcb, 0x93, 0x59, 0xcd,
    0x76, 0x79, 0x46, 0x37, 0xe5, 0x8c, 0x4c, 0x94, 0xb7, 0x23, 0x13, 0x54, 0x36, 0x73, 0x74, 0x87,
    0xf9, 0xa6, 0x16, 0x22, 0x40, 0x47, 0x00, 0xdd, 0x7a, 0x01, 0x26, 0xda, 0x02, 0x5d, 0x85, 0x37,
    0x0e, 0x0c, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_spyglass_png_len = 206;

static NSImage *s_heartImg = nil;
static NSImage *s_foodImg = nil;
static NSImage *s_armorImg = nil;
static NSImage *s_chatImg = nil;
static NSImage *s_perspectiveImg = nil;

typedef void (*TouchBarCallback)(int actionType, int intValue, const char* strValue);

enum {
    TB_ACTION_HOTBAR = 1,
    TB_ACTION_PERSPECTIVE = 2,
    TB_ACTION_CHAT = 3,
    TB_ACTION_MACRO = 4,
    TB_ACTION_MENU = 5,
    TB_ACTION_CLOSE_MENU = 6,
    TB_ACTION_LIVE_ACTIVITY_DISMISS = 7,
    TB_ACTION_LIVE_ACTIVITY_BUTTON = 8,
    TB_ACTION_MOD_ACTION = 9,
    TB_ACTION_KEY_PRESS = 10,
    TB_ACTION_KEY_RELEASE = 11,
    TB_ACTION_DEBUG_COMBO = 12
};

static NSColor *colorFromArgb(int argb) {
    CGFloat a = ((argb >> 24) & 0xFF) / 255.0;
    CGFloat r = ((argb >> 16) & 0xFF) / 255.0;
    CGFloat g = ((argb >> 8) & 0xFF) / 255.0;
    CGFloat b = (argb & 0xFF) / 255.0;
    if (a <= 0.01) a = 1.0;
    return [NSColor colorWithCalibratedRed:r green:g blue:b alpha:a];
}

static NSColor *lerpColor(NSColor *c1, NSColor *c2, CGFloat t) {
    NSColor *s1 = [c1 colorUsingColorSpace:[NSColorSpace genericRGBColorSpace]] ?: c1;
    NSColor *s2 = [c2 colorUsingColorSpace:[NSColorSpace genericRGBColorSpace]] ?: c2;
    CGFloat r = s1.redComponent + (s2.redComponent - s1.redComponent) * t;
    CGFloat g = s1.greenComponent + (s2.greenComponent - s1.greenComponent) * t;
    CGFloat b = s1.blueComponent + (s2.blueComponent - s1.blueComponent) * t;
    CGFloat a = s1.alphaComponent + (s2.alphaComponent - s1.alphaComponent) * t;
    return [NSColor colorWithCalibratedRed:r green:g blue:b alpha:a];
}

// -------------------------------------------------------------
// Custom Button Definition
// -------------------------------------------------------------
@interface CustomTouchBarButtonDef : NSObject
@property (nonatomic, copy) NSString *identifier;
@property (nonatomic, copy) NSString *label;
@property (nonatomic, copy) NSString *payload;
@property (nonatomic, assign) int actionType;
@property (nonatomic, assign) int intValue;
@property (nonatomic, assign) int iconOnly;
@property (nonatomic, assign) BOOL holdable;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSImage *icon;
@end

@implementation CustomTouchBarButtonDef
@end

// -------------------------------------------------------------
// Minecraft Button (replaces native Apple buttons)
// Supports optional Minecraft icon and authentic beveled look!
// -------------------------------------------------------------
@interface MinecraftButton : NSButton
@property (nonatomic, copy) void (^onClick)(void);
@property (nonatomic, strong) NSImage *icon;
@property (nonatomic, strong) NSColor *customBgColor;
@property (nonatomic, assign) CGFloat minButtonWidth;
@property (nonatomic, strong) NSLayoutConstraint *heightConstraint;
@property (nonatomic, assign) NSTimeInterval lastClickTime;
@end

@implementation MinecraftButton

- (instancetype)initWithTitle:(NSString *)title {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        self.title = title;
        self.bordered = NO;
        self.buttonType = NSButtonTypeMomentaryPushIn;
        self.target = self;
        self.action = @selector(onButtonAction:);
        self.wantsLayer = YES;
        self.lastClickTime = 0;
        self.minButtonWidth = 30.0;
        self.heightConstraint = [self.heightAnchor constraintEqualToConstant:30];
        self.heightConstraint.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)onButtonAction:(id)sender {
    NSTimeInterval now = [NSDate timeIntervalSinceReferenceDate];
    if (now - self.lastClickTime < 0.25) {
        return;
    }
    self.lastClickTime = now;
    if (self.onClick) {
        self.onClick();
    }
}

- (NSSize)intrinsicContentSize {
    if (self.icon && self.title.length == 0) {
        return NSMakeSize(30, 30);
    }
    CGFloat w = 0;
    if (self.icon) {
        w += 18.0;
    }
    if (self.title.length > 0) {
        NSDictionary *attrs = @{ NSFontAttributeName: [NSFont boldSystemFontOfSize:12] };
        NSSize textSize = [self.title sizeWithAttributes:attrs];
        w += (self.icon ? 5.0 : 0.0) + textSize.width;
    }
    w += 8.0;
    return NSMakeSize(MAX(w, self.minButtonWidth > 0 ? self.minButtonWidth : 30.0), 30);
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;
    BOOL isDown = [self.cell isHighlighted];

    // Background
    NSColor *bgColor;
    NSColor *topBevel;
    NSColor *bottomBevel;

    if (self.customBgColor) {
        NSColor *baseBg = self.customBgColor;
        bgColor = isDown ? lerpColor(baseBg, [NSColor blackColor], 0.35) : baseBg;
        topBevel = isDown ? lerpColor(baseBg, [NSColor blackColor], 0.55) : lerpColor(baseBg, [NSColor whiteColor], 0.42);
        bottomBevel = isDown ? lerpColor(baseBg, [NSColor whiteColor], 0.42) : lerpColor(baseBg, [NSColor blackColor], 0.55);
    } else {
        bgColor = isDown ? [NSColor colorWithCalibratedWhite:0.20 alpha:0.95] : [NSColor colorWithCalibratedWhite:0.28 alpha:0.95];
        topBevel = isDown ? [NSColor colorWithCalibratedWhite:0.10 alpha:1.0] : [NSColor colorWithCalibratedWhite:0.55 alpha:1.0];
        bottomBevel = isDown ? [NSColor colorWithCalibratedWhite:0.55 alpha:1.0] : [NSColor colorWithCalibratedWhite:0.10 alpha:1.0];
    }

    [bgColor setFill];
    NSRectFill(bounds);

    [topBevel setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(0, 0) toPoint:NSMakePoint(bounds.size.width - 1, 0)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(0, 0) toPoint:NSMakePoint(0, bounds.size.height - 1)];

    [bottomBevel setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(0, bounds.size.height - 1) toPoint:NSMakePoint(bounds.size.width - 1, bounds.size.height - 1)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(bounds.size.width - 1, 0) toPoint:NSMakePoint(bounds.size.width - 1, bounds.size.height - 1)];

    // Outer dark edge
    [[NSColor colorWithCalibratedWhite:0.04 alpha:1.0] setStroke];
    NSFrameRect(bounds);

    // Calculate content layout
    CGFloat iconW = self.icon ? 18.0 : 0.0;
    CGFloat iconH = self.icon ? 18.0 : 0.0;
    CGFloat spacing = (self.icon && self.title.length > 0) ? 6.0 : 0.0;

    NSDictionary *textAttrs = @{
        NSFontAttributeName: [NSFont boldSystemFontOfSize:12],
        NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.95 alpha:1.0]
    };
    NSDictionary *shadowAttrs = @{
        NSFontAttributeName: [NSFont boldSystemFontOfSize:12],
        NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.12 alpha:1.0]
    };
    NSSize textSize = self.title.length > 0 ? [self.title sizeWithAttributes:textAttrs] : NSZeroSize;
    CGFloat contentW = iconW + spacing + textSize.width;
    CGFloat startX = (bounds.size.width - contentW) / 2.0;

    // Draw Minecraft Icon (invert CTM so image is right-side up in flipped button)
    if (self.icon) {
        CGFloat iconX = startX;
        CGFloat iconY = (bounds.size.height - iconH) / 2.0;
        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        CGContextTranslateCTM(ctx, iconX, iconY + iconH);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [self.icon drawInRect:NSMakeRect(0, 0, iconW, iconH)
                     fromRect:NSZeroRect
                    operation:NSCompositingOperationSourceOver
                     fraction:1.0];
        CGContextRestoreGState(ctx);
    }

    // Draw text with Minecraft shadow
    if (self.title.length > 0) {
        CGFloat textX = startX + iconW + spacing;
        CGFloat textY = (bounds.size.height - textSize.height) / 2.0;
        [self.title drawAtPoint:NSMakePoint(textX + 1, textY + 1) withAttributes:shadowAttrs];
        [self.title drawAtPoint:NSMakePoint(textX, textY) withAttributes:textAttrs];
    }
}

@end

// -------------------------------------------------------------
// Holdable Touch Bar Key View (fires onPress on touch-down and
// onRelease on touch-up/cancel, enabling real key holding!)
// -------------------------------------------------------------
@interface MinecraftHoldKeyButton : NSView
@property (nonatomic, copy) NSString *label;
@property (nonatomic, strong) NSColor *customBgColor;
@property (nonatomic, assign) BOOL isPressed;
@property (nonatomic, strong) id<NSObject, NSCopying> activeTouchIdentity;
@property (nonatomic, copy) void (^onPress)(void);
@property (nonatomic, copy) void (^onRelease)(void);
@end

@implementation MinecraftHoldKeyButton

- (instancetype)initWithTitle:(NSString *)title {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        _label = [title copy] ?: @"";
        _isPressed = NO;
        self.wantsLayer = YES;
        self.allowedTouchTypes = NSTouchTypeMaskDirect;
        self.wantsRestingTouches = NO;
        [self.heightAnchor constraintEqualToConstant:30].active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)dealloc {
    if (_isPressed && _onRelease) {
        _onRelease();
    }
}

- (void)viewWillMoveToWindow:(NSWindow *)newWindow {
    [super viewWillMoveToWindow:newWindow];
    if (!newWindow) {
        [self releaseIfPressed];
    }
}

- (BOOL)isFlipped {
    return YES;
}

- (NSSize)intrinsicContentSize {
    NSDictionary *attrs = @{ NSFontAttributeName: [NSFont boldSystemFontOfSize:11.5] };
    NSSize textSize = self.label.length > 0 ? [self.label sizeWithAttributes:attrs] : NSZeroSize;
    return NSMakeSize(MAX(ceil(textSize.width + 12.0), 38.0), 30.0);
}

- (void)pressIfNeededWithIdentity:(id<NSObject, NSCopying>)identity {
    if (!self.isPressed) {
        self.isPressed = YES;
        self.activeTouchIdentity = identity;
        [self setNeedsDisplay:YES];
        if (self.onPress) {
            self.onPress();
        }
    }
}

- (void)releaseIfPressed {
    if (self.isPressed) {
        self.isPressed = NO;
        self.activeTouchIdentity = nil;
        [self setNeedsDisplay:YES];
        if (self.onRelease) {
            self.onRelease();
        }
    }
}

- (void)touchesBeganWithEvent:(NSEvent *)event {
    NSSet<NSTouch *> *began = [event touchesMatchingPhase:NSTouchPhaseBegan inView:self];
    if (began.count > 0) {
        [self pressIfNeededWithIdentity:began.anyObject.identity];
    }
}

- (void)touchesEndedWithEvent:(NSEvent *)event {
    NSSet<NSTouch *> *ended = [event touchesMatchingPhase:NSTouchPhaseEnded inView:self];
    for (NSTouch *t in ended) {
        if (!self.activeTouchIdentity || [t.identity isEqual:self.activeTouchIdentity]) {
            [self releaseIfPressed];
            return;
        }
    }
    NSSet<NSTouch *> *remaining = [event touchesMatchingPhase:(NSTouchPhaseBegan | NSTouchPhaseMoved | NSTouchPhaseStationary) inView:self];
    if (remaining.count == 0) {
        [self releaseIfPressed];
    }
}

- (void)touchesCancelledWithEvent:(NSEvent *)event {
    [self releaseIfPressed];
}

- (void)mouseDown:(NSEvent *)event {
    [self pressIfNeededWithIdentity:nil];
}

- (void)mouseUp:(NSEvent *)event {
    [self releaseIfPressed];
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;
    BOOL isDown = self.isPressed;

    NSColor *baseBg = self.customBgColor ?: [NSColor colorWithCalibratedWhite:0.26 alpha:0.95];
    NSColor *bgColor = isDown
        ? lerpColor(baseBg, [NSColor colorWithCalibratedRed:0.15 green:0.55 blue:0.75 alpha:1.0], 0.45)
        : baseBg;
    NSColor *topBevel = isDown
        ? [NSColor colorWithCalibratedWhite:0.10 alpha:1.0]
        : lerpColor(baseBg, [NSColor whiteColor], 0.40);
    NSColor *bottomBevel = isDown
        ? lerpColor(baseBg, [NSColor whiteColor], 0.40)
        : [NSColor colorWithCalibratedWhite:0.10 alpha:1.0];

    [bgColor setFill];
    NSRectFill(bounds);

    [topBevel setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(0, 0) toPoint:NSMakePoint(bounds.size.width - 1, 0)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(0, 0) toPoint:NSMakePoint(0, bounds.size.height - 1)];

    [bottomBevel setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(0, bounds.size.height - 1) toPoint:NSMakePoint(bounds.size.width - 1, bounds.size.height - 1)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(bounds.size.width - 1, 0) toPoint:NSMakePoint(bounds.size.width - 1, bounds.size.height - 1)];

    if (isDown) {
        [[NSColor colorWithCalibratedRed:0.35 green:0.90 blue:1.0 alpha:1.0] setStroke];
    } else {
        [[NSColor colorWithCalibratedWhite:0.04 alpha:1.0] setStroke];
    }
    NSFrameRect(bounds);

    if (self.label.length > 0) {
        NSDictionary *textAttrs = @{
            NSFontAttributeName: [NSFont boldSystemFontOfSize:11.5],
            NSForegroundColorAttributeName: isDown ? [NSColor whiteColor] : [NSColor colorWithCalibratedWhite:0.95 alpha:1.0]
        };
        NSDictionary *shadowAttrs = @{
            NSFontAttributeName: [NSFont boldSystemFontOfSize:11.5],
            NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.10 alpha:1.0]
        };
        NSSize textSize = [self.label sizeWithAttributes:textAttrs];
        CGFloat textX = (bounds.size.width - textSize.width) / 2.0;
        CGFloat textY = (bounds.size.height - textSize.height) / 2.0;
        [self.label drawAtPoint:NSMakePoint(textX + 1, textY + 1) withAttributes:shadowAttrs];
        [self.label drawAtPoint:NSMakePoint(textX, textY) withAttributes:textAttrs];
    }
}

@end

// -------------------------------------------------------------
// Minecraft Hotbar Slot View (Single slot with item + count)
// Correct upright item rendering and authentic slot styling!
// -------------------------------------------------------------
@interface MinecraftSlotView : NSButton
@property (nonatomic, assign) int slotIndex;
@property (nonatomic, assign) BOOL isSelected;
@property (nonatomic, strong) NSImage *itemImage;
@property (nonatomic, assign) int itemCount;
@property (nonatomic, copy) void (^onClick)(int slot);
@property (nonatomic, assign) NSTimeInterval lastClickTime;
@end

@implementation MinecraftSlotView

- (instancetype)initWithFrame:(NSRect)frame {
    self = [super initWithFrame:frame];
    if (self) {
        self.title = @"";
        self.bordered = NO;
        self.buttonType = NSButtonTypeMomentaryPushIn;
        self.target = self;
        self.action = @selector(onButtonAction:);
        self.wantsLayer = YES;
        self.lastClickTime = 0;
        [self.widthAnchor constraintEqualToConstant:30].active = YES;
        [self.heightAnchor constraintEqualToConstant:30].active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)onButtonAction:(id)sender {
    NSTimeInterval now = [NSDate timeIntervalSinceReferenceDate];
    if (now - self.lastClickTime < 0.25) {
        return;
    }
    self.lastClickTime = now;
    if (self.onClick) {
        self.onClick(self.slotIndex);
    }
}

- (NSSize)intrinsicContentSize {
    return NSMakeSize(30, 30);
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;

    // Slot dark translucent background
    [[NSColor colorWithCalibratedWhite:0.14 alpha:0.90] setFill];
    NSRectFill(bounds);

    // Bevels (Minecraft slot look)
    [[NSColor colorWithCalibratedWhite:0.04 alpha:1.0] setStroke];
    NSFrameRect(bounds);

    [[NSColor colorWithCalibratedWhite:0.22 alpha:1.0] setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(1, 1) toPoint:NSMakePoint(bounds.size.width - 2, 1)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(1, 1) toPoint:NSMakePoint(1, bounds.size.height - 2)];

    [[NSColor colorWithCalibratedWhite:0.42 alpha:1.0] setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(1, bounds.size.height - 2) toPoint:NSMakePoint(bounds.size.width - 2, bounds.size.height - 2)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(bounds.size.width - 2, 1) toPoint:NSMakePoint(bounds.size.width - 2, bounds.size.height - 2)];

    // If selected, draw Minecraft white selection border
    if (self.isSelected) {
        [[NSColor colorWithCalibratedWhite:0.96 alpha:1.0] setStroke];
        NSBezierPath *selPath = [NSBezierPath bezierPathWithRect:NSInsetRect(bounds, 0.5, 0.5)];
        [selPath setLineWidth:2.0];
        [selPath stroke];
    }

    // Draw item texture right-side up using CTM inverted transform
    if (self.itemImage) {
        NSRect imgRect = NSMakeRect(4, 4, 22, 22);
        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        CGContextTranslateCTM(ctx, imgRect.origin.x, imgRect.origin.y + imgRect.size.height);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [self.itemImage drawInRect:NSMakeRect(0, 0, imgRect.size.width, imgRect.size.height)
                          fromRect:NSZeroRect
                         operation:NSCompositingOperationSourceOver
                          fraction:1.0];
        CGContextRestoreGState(ctx);
    }

    // Draw item count at bottom-right corner
    if (self.itemCount > 1) {
        NSString *countStr = [NSString stringWithFormat:@"%d", self.itemCount];
        NSDictionary *shadowAttrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:10 weight:NSFontWeightBlack],
            NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.08 alpha:1.0]
        };
        NSDictionary *textAttrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:10 weight:NSFontWeightBlack],
            NSForegroundColorAttributeName: [NSColor whiteColor]
        };

        NSSize strSize = [countStr sizeWithAttributes:textAttrs];
        CGFloat x = bounds.size.width - strSize.width - 2;
        CGFloat y = bounds.size.height - strSize.height - 2;

        [countStr drawAtPoint:NSMakePoint(x + 1, y + 1) withAttributes:shadowAttrs];
        [countStr drawAtPoint:NSMakePoint(x, y) withAttributes:textAttrs];
    }
}

@end

// -------------------------------------------------------------
// Minecraft Hotbar Container
// -------------------------------------------------------------
@interface MinecraftHotbarContainerView : NSStackView
@property (nonatomic, strong) NSMutableArray<MinecraftSlotView*> *slotViews;
@end

@implementation MinecraftHotbarContainerView

- (instancetype)init {
    self = [super init];
    if (self) {
        self.orientation = NSUserInterfaceLayoutOrientationHorizontal;
        self.alignment = NSLayoutAttributeCenterY;
        self.spacing = 0.0;
        self.edgeInsets = NSEdgeInsetsMake(0, 0, 0, 0);
        _slotViews = [NSMutableArray array];
        [self.heightAnchor constraintEqualToConstant:30].active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

@end

// -------------------------------------------------------------
// Minecraft Stats View (Health, Hunger, Armor with custom sprites)
// Directly renders Minecraft pixel sprites and bold text values.
// -------------------------------------------------------------
@interface MinecraftTouchBarStatsView : NSView
@property (nonatomic, assign) float health;
@property (nonatomic, assign) float maxHealth;
@property (nonatomic, assign) int food;
@property (nonatomic, assign) int armor;
@end

@implementation MinecraftTouchBarStatsView

- (instancetype)init {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        _health = 20.0f;
        _maxHealth = 20.0f;
        _food = 20;
        _armor = 0;
        self.wantsLayer = YES;
        [self.heightAnchor constraintEqualToConstant:30].active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (BOOL)isFlipped {
    return YES;
}

- (NSSize)intrinsicContentSize {
    NSDictionary *textAttrs = @{
        NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:12 weight:NSFontWeightBold]
    };
    NSString *hpStr = [NSString stringWithFormat:@"%.0f", self.health];
    NSString *foodStr = [NSString stringWithFormat:@"%d", self.food];
    CGFloat w = 5.0 + 16.0 + 3.0 + [hpStr sizeWithAttributes:textAttrs].width
                    + 6.0 + 16.0 + 3.0 + [foodStr sizeWithAttributes:textAttrs].width;
    if (self.armor > 0) {
        NSString *armorStr = [NSString stringWithFormat:@"%d", self.armor];
        w += 6.0 + 16.0 + 3.0 + [armorStr sizeWithAttributes:textAttrs].width;
    }
    w += 5.0;
    return NSMakeSize(ceil(w), 30);
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;

    // Slot dark translucent background
    [[NSColor colorWithCalibratedWhite:0.14 alpha:0.90] setFill];
    NSRectFill(bounds);

    // Bevel borders
    [[NSColor colorWithCalibratedWhite:0.04 alpha:1.0] setStroke];
    NSFrameRect(bounds);

    [[NSColor colorWithCalibratedWhite:0.22 alpha:1.0] setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(1, 1) toPoint:NSMakePoint(bounds.size.width - 2, 1)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(1, 1) toPoint:NSMakePoint(1, bounds.size.height - 2)];

    [[NSColor colorWithCalibratedWhite:0.42 alpha:1.0] setStroke];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(1, bounds.size.height - 2) toPoint:NSMakePoint(bounds.size.width - 2, bounds.size.height - 2)];
    [NSBezierPath strokeLineFromPoint:NSMakePoint(bounds.size.width - 2, 1) toPoint:NSMakePoint(bounds.size.width - 2, bounds.size.height - 2)];

    NSDictionary *textAttrs = @{
        NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:12 weight:NSFontWeightBold],
        NSForegroundColorAttributeName: [NSColor whiteColor]
    };
    NSDictionary *shadowAttrs = @{
        NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:12 weight:NSFontWeightBold],
        NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.10 alpha:1.0]
    };

    __block CGFloat curX = 5.0;
    CGFloat iconH = 16.0;
    CGFloat iconW = 16.0;
    CGFloat iconY = (bounds.size.height - iconH) / 2.0;
    CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
    [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];

    void (^drawIcon)(NSImage *) = ^(NSImage *img) {
        if (!img) return;
        CGContextSaveGState(ctx);
        CGContextTranslateCTM(ctx, curX, iconY + iconH);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [img drawInRect:NSMakeRect(0, 0, iconW, iconH)
               fromRect:NSZeroRect
              operation:NSCompositingOperationSourceOver
               fraction:1.0];
        CGContextRestoreGState(ctx);
    };

    void (^drawVal)(NSString *) = ^(NSString *val) {
        NSSize sz = [val sizeWithAttributes:textAttrs];
        CGFloat textY = (bounds.size.height - sz.height) / 2.0;
        [val drawAtPoint:NSMakePoint(curX + 1, textY + 1) withAttributes:shadowAttrs];
        [val drawAtPoint:NSMakePoint(curX, textY) withAttributes:textAttrs];
        curX += sz.width;
    };

    // 1. Heart
    drawIcon(s_heartImg);
    curX += iconW + 3;
    NSString *hpStr = [NSString stringWithFormat:@"%.0f", self.health];
    drawVal(hpStr);
    curX += 6;

    // 2. Food
    drawIcon(s_foodImg);
    curX += iconW + 3;
    NSString *foodStr = [NSString stringWithFormat:@"%d", self.food];
    drawVal(foodStr);

    // 3. Armor (if > 0)
    if (self.armor > 0) {
        curX += 6;
        drawIcon(s_armorImg);
        curX += iconW + 3;
        NSString *armorStr = [NSString stringWithFormat:@"%d", self.armor];
        drawVal(armorStr);
    }
}

@end

// -------------------------------------------------------------
// Live Activity Button Definition & Full-Bar Banner View
// -------------------------------------------------------------
@interface LiveActivityButtonDef : NSObject
@property (nonatomic, copy) NSString *btnId;
@property (nonatomic, copy) NSString *label;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSImage *icon;
@end

@implementation LiveActivityButtonDef
@end

@interface MinecraftLiveActivityView : NSView
@property (nonatomic, copy) NSString *activityId;
@property (nonatomic, copy) NSString *titleText;
@property (nonatomic, copy) NSString *subtitleText;
@property (nonatomic, strong) NSColor *titleColor;
@property (nonatomic, strong) NSColor *subtitleColor;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSColor *flashColor;
@property (nonatomic, assign) int flashCount;
@property (nonatomic, assign) BOOL dismissible;
@property (nonatomic, strong) NSImage *icon;
@property (nonatomic, strong) NSMutableArray<MinecraftButton*> *actionButtons;
@property (nonatomic, strong) MinecraftButton *dismissBtn;
@property (nonatomic, assign) NSTimeInterval animStartTime;
@property (nonatomic, strong) NSTimer *flashTimer;
@property (nonatomic, strong) NSLayoutConstraint *targetWidthConstraint;
@property (nonatomic, copy) void (^onDismissCallback)(void);
@property (nonatomic, copy) void (^onActionCallback)(int index, NSString *btnId);
@end

@implementation MinecraftLiveActivityView

- (instancetype)initWithFrame:(NSRect)frame {
    self = [super initWithFrame:frame];
    if (self) {
        _actionButtons = [NSMutableArray array];
        _bgColor = [NSColor colorWithCalibratedRed:0.14 green:0.14 blue:0.14 alpha:1.0];
        _flashColor = [NSColor colorWithCalibratedRed:1.0 green:0.75 blue:0.0 alpha:1.0];
        _titleColor = [NSColor colorWithCalibratedRed:1.0 green:0.84 blue:0.0 alpha:1.0];
        _subtitleColor = [NSColor whiteColor];
        self.wantsLayer = YES;

        NSLayoutConstraint *hc = [self.heightAnchor constraintEqualToConstant:30];
        hc.active = YES;
        NSLayoutConstraint *minWc = [self.widthAnchor constraintGreaterThanOrEqualToConstant:200.0];
        minWc.priority = NSLayoutPriorityDefaultHigh;
        minWc.active = YES;
        self.targetWidthConstraint = [self.widthAnchor constraintEqualToConstant:600.0];
        self.targetWidthConstraint.priority = NSLayoutPriorityDefaultLow;
        self.targetWidthConstraint.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)dealloc {
    [self stopFlashAnimation];
}

- (BOOL)isFlipped {
    return YES;
}

- (NSSize)intrinsicContentSize {
    return NSMakeSize(NSViewNoIntrinsicMetric, 30.0);
}

- (void)syncWidthWithTouchBarContainer {
    if (!self.targetWidthConstraint) return;
    NSView *contentView = self.window ? self.window.contentView : nil;
    CGFloat contentW = contentView ? contentView.bounds.size.width : 0.0;
    CGFloat detectedW = 0.0;

    NSView *ancestor = self.superview;
    while (ancestor && ancestor != contentView) {
        NSString *clsName = NSStringFromClass([ancestor class]);
        CGFloat aw = ancestor.bounds.size.width;
        if (aw >= 200.0 && aw <= 1085.0) {
            if ([clsName containsString:@"TouchBarView"]) {
                detectedW = aw;
                break;
            }
            if (detectedW <= 0.0 && (contentW <= 0.0 || aw < contentW - 1.0)) {
                detectedW = aw;
            }
        }
        ancestor = ancestor.superview;
    }

    if (detectedW >= 200.0 && detectedW <= 1085.0 && fabs(self.targetWidthConstraint.constant - detectedW) > 1.0) {
        self.targetWidthConstraint.constant = detectedW;
    }
}

- (void)layoutLiveSubviews {
    [self syncWidthWithTouchBarContainer];

    CGFloat effectiveW = self.bounds.size.width;
    if (effectiveW < 10.0) {
        effectiveW = self.targetWidthConstraint ? self.targetWidthConstraint.constant : 600.0;
    }
    NSRect vis = self.visibleRect;
    if (!NSIsEmptyRect(vis) && vis.size.width > 80.0 && NSMaxX(vis) < effectiveW) {
        effectiveW = NSMaxX(vis);
    }

    CGFloat h = self.bounds.size.height > 1.0 ? self.bounds.size.height : 30.0;
    CGFloat y = 0.0;
    CGFloat minRightX = 0.0;

    if (self.dismissBtn) {
        self.dismissBtn.frame = NSMakeRect(0.0, y, 26.0, h);
        [self.dismissBtn setNeedsDisplay:YES];
        minRightX = 28.0;
    }

    CGFloat rightX = effectiveW;
    for (MinecraftButton *btn in [self.actionButtons reverseObjectEnumerator]) {
        NSSize sz = [btn intrinsicContentSize];
        CGFloat bw = MAX(ceil(sz.width), 42.0);
        if (rightX - bw < minRightX) {
            bw = MAX(0.0, rightX - minRightX);
        }
        rightX -= bw;
        btn.frame = NSMakeRect(rightX, y, bw, h);
        [btn setNeedsDisplay:YES];
    }
}

- (void)stopFlashAnimation {
    if (self.flashTimer) {
        [self.flashTimer invalidate];
        self.flashTimer = nil;
    }
}

- (void)updateWithActivityId:(NSString *)activityId
                       title:(NSString *)title
                    subtitle:(NSString *)subtitle
                  titleColor:(NSColor *)titleColor
               subtitleColor:(NSColor *)subtitleColor
                     bgColor:(NSColor *)bgColor
                  flashColor:(NSColor *)flashColor
                  flashCount:(int)flashCount
                 dismissible:(BOOL)dismissible
                        icon:(NSImage *)icon
                     buttons:(NSArray<LiveActivityButtonDef*> *)buttonDefs {
    [self stopFlashAnimation];

    self.activityId = activityId ?: @"";
    self.titleText = title ?: @"";
    self.subtitleText = subtitle ?: @"";
    self.titleColor = titleColor ?: [NSColor colorWithCalibratedRed:1.0 green:0.84 blue:0.0 alpha:1.0];
    self.subtitleColor = subtitleColor ?: [NSColor whiteColor];
    self.bgColor = bgColor ?: [NSColor colorWithCalibratedRed:0.14 green:0.14 blue:0.14 alpha:1.0];
    self.flashColor = flashColor ?: [NSColor colorWithCalibratedRed:1.0 green:0.75 blue:0.0 alpha:1.0];
    self.flashCount = MAX(0, flashCount);
    self.dismissible = dismissible;
    self.icon = icon;

    if (self.dismissBtn) {
        [self.dismissBtn removeFromSuperview];
        self.dismissBtn = nil;
    }
    for (MinecraftButton *b in self.actionButtons) {
        [b removeFromSuperview];
    }
    [self.actionButtons removeAllObjects];

    __weak typeof(self) weakSelf = self;

    if (self.dismissible) {
        MinecraftButton *xBtn = [[MinecraftButton alloc] initWithTitle:@"✕"];
        xBtn.heightConstraint.active = NO;
        xBtn.autoresizingMask = NSViewNotSizable;
        xBtn.minButtonWidth = 26.0;
        xBtn.customBgColor = [NSColor colorWithCalibratedRed:0.42 green:0.11 blue:0.11 alpha:1.0];
        xBtn.onClick = ^{
            if (weakSelf.onDismissCallback) {
                weakSelf.onDismissCallback();
            }
        };
        self.dismissBtn = xBtn;
        [self addSubview:xBtn];
    }

    for (NSUInteger i = 0; i < buttonDefs.count; i++) {
        LiveActivityButtonDef *def = buttonDefs[i];
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:def.label ?: @""];
        btn.heightConstraint.active = NO;
        btn.autoresizingMask = NSViewNotSizable;
        btn.minButtonWidth = 42.0;
        btn.icon = def.icon;
        btn.customBgColor = def.bgColor;
        NSInteger idx = (NSInteger)i;
        NSString *bId = [def.btnId copy];
        btn.onClick = ^{
            if (weakSelf.onActionCallback) {
                weakSelf.onActionCallback((int)idx, bId ?: @"");
            }
        };
        [self.actionButtons addObject:btn];
        [self addSubview:btn];
    }

    self.animStartTime = [NSDate timeIntervalSinceReferenceDate];
    if (self.flashCount > 0) {
        self.flashTimer = [NSTimer scheduledTimerWithTimeInterval:(1.0 / 60.0) repeats:YES block:^(NSTimer * _Nonnull timer) {
            __strong typeof(weakSelf) strongSelf = weakSelf;
            if (!strongSelf) {
                [timer invalidate];
                return;
            }
            NSTimeInterval elapsed = [NSDate timeIntervalSinceReferenceDate] - strongSelf.animStartTime;
            if (elapsed >= strongSelf.flashCount * 1.1) {
                [strongSelf stopFlashAnimation];
            }
            [strongSelf setNeedsDisplay:YES];
        }];
    }

    [self layoutLiveSubviews];
    [self setNeedsLayout:YES];
    [self setNeedsDisplay:YES];
}

- (void)setFrameSize:(NSSize)newSize {
    [super setFrameSize:newSize];
    [self layoutLiveSubviews];
    [self setNeedsDisplay:YES];
}

- (void)viewDidMoveToSuperview {
    [super viewDidMoveToSuperview];
    [self layoutLiveSubviews];
    __weak typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [weakSelf layoutLiveSubviews];
        [weakSelf setNeedsDisplay:YES];
    });
}

- (void)viewDidMoveToWindow {
    [super viewDidMoveToWindow];
    [self layoutLiveSubviews];
    __weak typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [weakSelf layoutLiveSubviews];
        [weakSelf setNeedsDisplay:YES];
    });
}

- (void)layout {
    [super layout];
    [self layoutLiveSubviews];
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;
    NSTimeInterval elapsed = [NSDate timeIntervalSinceReferenceDate] - self.animStartTime;
    double cycleDur = 1.1;
    double totalShineDur = self.flashCount * cycleDur;

    BOOL hasShine = (self.flashCount > 0 && elapsed >= 0 && elapsed < totalShineDur);
    double phase = hasShine ? (fmod(elapsed, cycleDur) / cycleDur) : 0.0;

    // 1. Frameless dark Minecraft background (zero border around party invite or advancement)
    [self.bgColor setFill];
    NSRectFill(bounds);

    CGFloat effectiveW = bounds.size.width;
    NSRect vis = self.visibleRect;
    if (!NSIsEmptyRect(vis) && vis.size.width > 80.0 && NSMaxX(vis) < effectiveW) {
        effectiveW = NSMaxX(vis);
    }

    CGFloat contentLeftX = self.dismissBtn ? 32.0 : 8.0;
    CGFloat contentRightX = effectiveW - 4.0;
    for (MinecraftButton *btn in self.actionButtons) {
        if (!btn.isHidden) {
            contentRightX = MIN(contentRightX, btn.frame.origin.x - 6.0);
        }
    }

    // 2. Left Icon (22x22 upright via CTM flip)
    if (self.icon) {
        CGFloat iconSize = 22.0;
        CGFloat iconY = (bounds.size.height - iconSize) / 2.0;
        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        CGContextTranslateCTM(ctx, contentLeftX, iconY + iconSize);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [self.icon drawInRect:NSMakeRect(0, 0, iconSize, iconSize)
                     fromRect:NSZeroRect
                    operation:NSCompositingOperationSourceOver
                     fraction:1.0];
        CGContextRestoreGState(ctx);
        contentLeftX += iconSize + 7.0;
    }

    // 3. Text labels (title + optional subtitle)
    CGFloat textWidth = MAX(0.0, contentRightX - contentLeftX);
    if (textWidth > 10.0) {
        NSMutableParagraphStyle *pStyle = [[NSMutableParagraphStyle alloc] init];
        pStyle.lineBreakMode = NSLineBreakByTruncatingTail;

        NSColor *shadowCol = [NSColor colorWithCalibratedWhite:0.05 alpha:0.95];

        if (self.subtitleText.length > 0) {
            NSDictionary *titleAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:11],
                NSForegroundColorAttributeName: self.titleColor,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *titleShadowAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:11],
                NSForegroundColorAttributeName: shadowCol,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *subAttrs = @{
                NSFontAttributeName: [NSFont systemFontOfSize:9.5],
                NSForegroundColorAttributeName: self.subtitleColor,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *subShadowAttrs = @{
                NSFontAttributeName: [NSFont systemFontOfSize:9.5],
                NSForegroundColorAttributeName: shadowCol,
                NSParagraphStyleAttributeName: pStyle
            };

            [self.titleText drawInRect:NSMakeRect(contentLeftX + 1, 3.0, textWidth, 14) withAttributes:titleShadowAttrs];
            [self.titleText drawInRect:NSMakeRect(contentLeftX, 2.0, textWidth, 14) withAttributes:titleAttrs];

            [self.subtitleText drawInRect:NSMakeRect(contentLeftX + 1, 16.5, textWidth, 12) withAttributes:subShadowAttrs];
            [self.subtitleText drawInRect:NSMakeRect(contentLeftX, 15.5, textWidth, 12) withAttributes:subAttrs];
        } else if (self.titleText.length > 0) {
            NSDictionary *titleAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:12],
                NSForegroundColorAttributeName: self.titleColor,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *titleShadowAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:12],
                NSForegroundColorAttributeName: shadowCol,
                NSParagraphStyleAttributeName: pStyle
            };
            [self.titleText drawInRect:NSMakeRect(contentLeftX + 1, 8.0, textWidth, 16) withAttributes:titleShadowAttrs];
            [self.titleText drawInRect:NSMakeRect(contentLeftX, 7.0, textWidth, 16) withAttributes:titleAttrs];
        }
    }

    // 4. Shiny specular sweep animation rendered ABOVE the icon and text
    if (hasShine) {
        double activeT = phase / 0.72;
        if (activeT >= 0.0 && activeT <= 1.0) {
            CGFloat sweepX = (CGFloat)(activeT * (bounds.size.width + 160.0) - 80.0);
            CGFloat slant = 24.0;

            [NSGraphicsContext saveGraphicsState];
            [NSBezierPath clipRect:bounds];

            // Outer soft glow sheen (width 56)
            NSBezierPath *auraPath = [NSBezierPath bezierPath];
            [auraPath moveToPoint:NSMakePoint(sweepX - 18.0, 0)];
            [auraPath lineToPoint:NSMakePoint(sweepX + 38.0, 0)];
            [auraPath lineToPoint:NSMakePoint(sweepX + 38.0 - slant, bounds.size.height)];
            [auraPath lineToPoint:NSMakePoint(sweepX - 18.0 - slant, bounds.size.height)];
            [auraPath closePath];
            [[self.flashColor colorWithAlphaComponent:0.18] setFill];
            [auraPath fill];

            // Core bright white reflection band (width 18)
            NSBezierPath *corePath = [NSBezierPath bezierPath];
            [corePath moveToPoint:NSMakePoint(sweepX, 0)];
            [corePath lineToPoint:NSMakePoint(sweepX + 18.0, 0)];
            [corePath lineToPoint:NSMakePoint(sweepX + 18.0 - slant, bounds.size.height)];
            [corePath lineToPoint:NSMakePoint(sweepX - slant, bounds.size.height)];
            [corePath closePath];
            [[[NSColor whiteColor] colorWithAlphaComponent:0.42] setFill];
            [corePath fill];

            // Trailing secondary thin reflection line (width 6)
            NSBezierPath *trailPath = [NSBezierPath bezierPath];
            [trailPath moveToPoint:NSMakePoint(sweepX - 24.0, 0)];
            [trailPath lineToPoint:NSMakePoint(sweepX - 18.0, 0)];
            [trailPath lineToPoint:NSMakePoint(sweepX - 18.0 - slant, bounds.size.height)];
            [trailPath lineToPoint:NSMakePoint(sweepX - 24.0 - slant, bounds.size.height)];
            [trailPath closePath];
            [[[NSColor whiteColor] colorWithAlphaComponent:0.24] setFill];
            [trailPath fill];

            // Crisp specular glint pixels along the sweep
            [[[NSColor whiteColor] colorWithAlphaComponent:0.85] setFill];
            NSRectFill(NSMakeRect(sweepX + 6.0, 4.0, 2.0, 2.0));
            NSRectFill(NSMakeRect(sweepX - 7.0, 21.0, 2.0, 2.0));

            [NSGraphicsContext restoreGraphicsState];
        }
    }
}

@end

// -------------------------------------------------------------
// TouchBar Bridge Delegate
// -------------------------------------------------------------
@interface TouchBarBridgeDelegate : NSObject <NSTouchBarDelegate>
@property (nonatomic, assign) TouchBarCallback callback;
@property (nonatomic, strong) NSStackView *rootContainer;
@property (nonatomic, strong) MinecraftHotbarContainerView *hotbarContainer;
@property (nonatomic, strong) MinecraftTouchBarStatsView *statsView;
@property (nonatomic, strong) MinecraftButton *perspectiveBtn;
@property (nonatomic, strong) MinecraftButton *chatBtn;
@property (nonatomic, strong) MinecraftLiveActivityView *liveActivityView;
@property (nonatomic, strong) NSMutableArray<LiveActivityButtonDef*> *pendingLiveButtons;
@property (nonatomic, strong) NSMutableDictionary<NSString*, CustomTouchBarButtonDef*> *customButtons;
@property (nonatomic, strong) NSMutableArray<NSString*> *macroLabels;
@property (nonatomic, strong) NSMutableArray<NSString*> *macroCommands;
- (void)ensureRootContainer;
- (NSView *)viewForWidgetIdentifier:(NSString *)identifier;
@end

@implementation TouchBarBridgeDelegate

- (void)ensureRootContainer {
    if (!self.rootContainer) {
        self.rootContainer = [[NSStackView alloc] init];
        self.rootContainer.orientation = NSUserInterfaceLayoutOrientationHorizontal;
        self.rootContainer.alignment = NSLayoutAttributeCenterY;
        self.rootContainer.spacing = 0.0;
        self.rootContainer.edgeInsets = NSEdgeInsetsMake(0, 0, 0, 0);
        [self.rootContainer.heightAnchor constraintEqualToConstant:30].active = YES;
        [self.rootContainer setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
}

- (NSView *)viewForWidgetIdentifier:(NSString *)identifier {
    __weak typeof(self) weakSelf = self;

    if ([identifier isEqualToString:@"com.timi2506.touchbar.hotbar"]) {
        if (!self.hotbarContainer) {
            self.hotbarContainer = [[MinecraftHotbarContainerView alloc] init];
        }
        return self.hotbarContainer;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.stats"]) {
        if (!self.statsView) {
            self.statsView = [[MinecraftTouchBarStatsView alloc] init];
        }
        return self.statsView;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.perspective"]) {
        if (!self.perspectiveBtn) {
            self.perspectiveBtn = [[MinecraftButton alloc] initWithTitle:@"1st"];
            self.perspectiveBtn.icon = s_perspectiveImg;
            self.perspectiveBtn.onClick = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_PERSPECTIVE, 0, "");
                }
            };
        }
        return self.perspectiveBtn;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.chat"]) {
        if (!self.chatBtn) {
            self.chatBtn = [[MinecraftButton alloc] initWithTitle:@"Chat"];
            self.chatBtn.icon = s_chatImg;
            self.chatBtn.onClick = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_CHAT, 0, "");
                }
            };
        }
        return self.chatBtn;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.close_menu"]) {
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:@"✕ Back"];
        btn.onClick = ^{
            if (weakSelf.callback) {
                weakSelf.callback(TB_ACTION_CLOSE_MENU, 0, "");
            }
        };
        return btn;
    }

    CustomTouchBarButtonDef *btnDef = self.customButtons[identifier];
    if (btnDef) {
        if (btnDef.holdable) {
            MinecraftHoldKeyButton *holdBtn = [[MinecraftHoldKeyButton alloc] initWithTitle:btnDef.label];
            holdBtn.customBgColor = btnDef.bgColor;
            holdBtn.onPress = ^{
                if (weakSelf.callback) {
                    const char *p = [btnDef.payload UTF8String];
                    weakSelf.callback(TB_ACTION_KEY_PRESS, btnDef.intValue, p ? p : "");
                }
            };
            holdBtn.onRelease = ^{
                if (weakSelf.callback) {
                    const char *p = [btnDef.payload UTF8String];
                    weakSelf.callback(TB_ACTION_KEY_RELEASE, btnDef.intValue, p ? p : "");
                }
            };
            return holdBtn;
        }
        NSString *title = (btnDef.iconOnly && btnDef.icon) ? @"" : btnDef.label;
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:title];
        btn.icon = btnDef.icon;
        btn.customBgColor = btnDef.bgColor;
        btn.onClick = ^{
            if (weakSelf.callback) {
                const char *p = [btnDef.payload UTF8String];
                weakSelf.callback(btnDef.actionType, btnDef.intValue, p ? p : "");
            }
        };
        return btn;
    }

    if ([identifier hasPrefix:@"com.timi2506.touchbar.macro."]) {
        NSInteger idx = [[identifier stringByReplacingOccurrencesOfString:@"com.timi2506.touchbar.macro." withString:@""] integerValue];
        if (idx >= 0 && idx < (NSInteger)self.macroLabels.count) {
            NSString *label = self.macroLabels[idx];
            MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:label];
            btn.onClick = ^{
                if (weakSelf.callback && idx < (NSInteger)weakSelf.macroCommands.count) {
                    const char *cmd = [weakSelf.macroCommands[idx] UTF8String];
                    weakSelf.callback(TB_ACTION_MACRO, (int)idx, cmd ? cmd : "");
                }
            };
            return btn;
        }
    }

    return nil;
}

- (NSTouchBarItem *)touchBar:(NSTouchBar *)touchBar makeItemForIdentifier:(NSTouchBarItemIdentifier)identifier {
    __weak typeof(self) weakSelf = self;

    if ([identifier isEqualToString:@"com.timi2506.touchbar.root"]) {
        NSCustomTouchBarItem *item = [[NSCustomTouchBarItem alloc] initWithIdentifier:identifier];
        [self ensureRootContainer];
        item.view = self.rootContainer;
        return item;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.live_activity"]) {
        NSCustomTouchBarItem *item = [[NSCustomTouchBarItem alloc] initWithIdentifier:identifier];
        if (!self.liveActivityView) {
            self.liveActivityView = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, 680, 30)];
            self.liveActivityView.onDismissCallback = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
                }
            };
            self.liveActivityView.onActionCallback = ^(int index, NSString *btnId) {
                if (weakSelf.callback) {
                    const char *cId = [btnId UTF8String];
                    weakSelf.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
                }
            };
        }
        item.view = self.liveActivityView;
        return item;
    }

    NSView *v = [self viewForWidgetIdentifier:identifier];
    if (v) {
        NSCustomTouchBarItem *item = [[NSCustomTouchBarItem alloc] initWithIdentifier:identifier];
        item.view = v;
        return item;
    }
    return nil;
}

@end

static TouchBarBridgeDelegate *s_delegate = nil;
static NSTouchBar *s_touchBar = nil;

void touchbar_init(TouchBarCallback cb) {
    dispatch_async(dispatch_get_main_queue(), ^{
        // Ensure default embedded Minecraft sprites are ready immediately
        if (!s_heartImg) s_heartImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_heart_png length:s_default_heart_png_len]];
        if (!s_foodImg) s_foodImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_food_png length:s_default_food_png_len]];
        if (!s_armorImg) s_armorImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_armor_png length:s_default_armor_png_len]];
        if (!s_chatImg) s_chatImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_chat_png length:s_default_chat_png_len]];
        if (!s_perspectiveImg) s_perspectiveImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_spyglass_png length:s_default_spyglass_png_len]];

        if (!s_delegate) {
            s_delegate = [[TouchBarBridgeDelegate alloc] init];
            s_delegate.customButtons = [NSMutableDictionary dictionary];
            s_delegate.macroLabels = [NSMutableArray array];
            s_delegate.macroCommands = [NSMutableArray array];
            s_delegate.pendingLiveButtons = [NSMutableArray array];
        }
        s_delegate.callback = cb;

        if (!s_delegate.liveActivityView) {
            __weak typeof(s_delegate) weakDel = s_delegate;
            MinecraftLiveActivityView *lv = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, 680, 30)];
            lv.onDismissCallback = ^{
                if (weakDel.callback) {
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
                }
            };
            lv.onActionCallback = ^(int index, NSString *btnId) {
                if (weakDel.callback) {
                    const char *cId = [btnId UTF8String];
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
                }
            };
            s_delegate.liveActivityView = lv;
        }

        if (!s_touchBar) {
            s_touchBar = [[NSTouchBar alloc] init];
            s_touchBar.delegate = s_delegate;
            [s_delegate ensureRootContainer];
            s_touchBar.defaultItemIdentifiers = @[];
        }

        [NSApplication sharedApplication].touchBar = s_touchBar;
        for (NSWindow *win in [NSApplication sharedApplication].windows) {
            win.touchBar = s_touchBar;
        }
    });
}

// -------------------------------------------------------------
// Hotbar Slots Management (Tappable NSButton slots)
// -------------------------------------------------------------

void touchbar_clear_hotbar_slots() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.hotbarContainer) {
            NSArray<NSView*> *existing = [s_delegate.hotbarContainer.arrangedSubviews copy];
            for (NSView *v in existing) {
                [s_delegate.hotbarContainer removeArrangedSubview:v];
                [v removeFromSuperview];
            }
            [s_delegate.hotbarContainer.slotViews removeAllObjects];
        }
    });
}

void touchbar_add_hotbar_slot(int slotIndex, int isSelected, int count, const void *pngBytes, int pngLen) {
    NSData *data = (pngBytes && pngLen > 0) ? [NSData dataWithBytes:pngBytes length:pngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.hotbarContainer) {
            MinecraftSlotView *slotView = [[MinecraftSlotView alloc] initWithFrame:NSMakeRect(0, 0, 30, 30)];
            slotView.slotIndex = slotIndex;
            slotView.isSelected = (isSelected != 0);
            slotView.itemImage = img;
            slotView.itemCount = count;
            slotView.onClick = ^(int slot) {
                if (s_delegate && s_delegate.callback) {
                    s_delegate.callback(TB_ACTION_HOTBAR, slot, "");
                }
            };
            [s_delegate.hotbarContainer addArrangedSubview:slotView];
            [s_delegate.hotbarContainer.slotViews addObject:slotView];
        }
    });
}

void touchbar_update_hotbar_selection(int selectedSlot) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.hotbarContainer) {
            for (MinecraftSlotView *slot in s_delegate.hotbarContainer.slotViews) {
                slot.isSelected = (slot.slotIndex == selectedSlot);
                [slot setNeedsDisplay:YES];
            }
        }
    });
}

void touchbar_set_hud_icons(const void *heartBytes, int heartLen,
                            const void *foodBytes, int foodLen,
                            const void *armorBytes, int armorLen) {
    NSData *hData = (heartBytes && heartLen > 0) ? [NSData dataWithBytes:heartBytes length:heartLen] : nil;
    NSData *fData = (foodBytes && foodLen > 0) ? [NSData dataWithBytes:foodBytes length:foodLen] : nil;
    NSData *aData = (armorBytes && armorLen > 0) ? [NSData dataWithBytes:armorBytes length:armorLen] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (hData) s_heartImg = [[NSImage alloc] initWithData:hData];
        if (fData) s_foodImg = [[NSImage alloc] initWithData:fData];
        if (aData) s_armorImg = [[NSImage alloc] initWithData:aData];

        if (s_delegate && s_delegate.statsView) {
            [s_delegate.statsView setNeedsDisplay:YES];
        }
    });
}

void touchbar_set_stats_values(float health, float maxHealth, int food, int armor) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.statsView) {
            s_delegate.statsView.health = health;
            s_delegate.statsView.maxHealth = maxHealth;
            s_delegate.statsView.food = food;
            s_delegate.statsView.armor = armor;
            [s_delegate.statsView invalidateIntrinsicContentSize];
            [s_delegate.statsView setNeedsDisplay:YES];
        }
    });
}

void touchbar_set_perspective(const char *perspectiveText) {
    if (!perspectiveText) return;
    NSString *txt = [NSString stringWithUTF8String:perspectiveText];
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.perspectiveBtn) {
            s_delegate.perspectiveBtn.title = txt;
            [s_delegate.perspectiveBtn invalidateIntrinsicContentSize];
            [s_delegate.perspectiveBtn setNeedsDisplay:YES];
        }
    });
}

void touchbar_clear_custom_buttons() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.customButtons removeAllObjects];
        }
    });
}

void touchbar_register_button(const char *identifier, const char *label, const char *payload,
                              int actionType, int intValue, int iconOnly,
                              const void *iconPngBytes, int iconPngLen) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSString *pay = payload ? [NSString stringWithUTF8String:payload] : @"";
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            CustomTouchBarButtonDef *def = [[CustomTouchBarButtonDef alloc] init];
            def.identifier = ident;
            def.label = lbl;
            def.payload = pay;
            def.actionType = actionType;
            def.intValue = intValue;
            def.iconOnly = iconOnly;
            def.holdable = NO;
            def.icon = img;
            s_delegate.customButtons[ident] = def;
        }
    });
}

void touchbar_register_hold_button(const char *identifier, const char *label, const char *payload,
                                   int intValue, int bgColorArgb) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSString *pay = payload ? [NSString stringWithUTF8String:payload] : @"";
    NSColor *bg = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            CustomTouchBarButtonDef *def = [[CustomTouchBarButtonDef alloc] init];
            def.identifier = ident;
            def.label = lbl;
            def.payload = pay;
            def.actionType = TB_ACTION_KEY_PRESS;
            def.intValue = intValue;
            def.iconOnly = 0;
            def.holdable = YES;
            def.bgColor = bg;
            s_delegate.customButtons[ident] = def;
        }
    });
}

void touchbar_clear_macros() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.macroLabels removeAllObjects];
            [s_delegate.macroCommands removeAllObjects];
        }
    });
}

void touchbar_add_macro(const char *label, const char *command) {
    if (!label || !command) return;
    NSString *lbl = [NSString stringWithUTF8String:label];
    NSString *cmd = [NSString stringWithUTF8String:command];
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.macroLabels addObject:lbl];
            [s_delegate.macroCommands addObject:cmd];
        }
    });
}

void touchbar_set_active_items(const char *itemsCsv) {
    NSString *csv = itemsCsv ? [NSString stringWithUTF8String:itemsCsv] : @"";
    NSArray *items = [csv componentsSeparatedByString:@","];
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_touchBar && s_delegate) {
            [s_delegate ensureRootContainer];

            NSArray<NSView*> *existing = [s_delegate.rootContainer.arrangedSubviews copy];
            for (NSView *v in existing) {
                [s_delegate.rootContainer removeArrangedSubview:v];
                [v removeFromSuperview];
            }

            BOOL hasAny = NO;
            for (NSString *item in items) {
                NSString *trimmed = [item stringByTrimmingCharactersInSet:[NSCharacterSet whitespaceCharacterSet]];
                if (trimmed.length > 0) {
                    NSView *v = [s_delegate viewForWidgetIdentifier:trimmed];
                    if (v && ![s_delegate.rootContainer.arrangedSubviews containsObject:v]) {
                        [s_delegate.rootContainer addArrangedSubview:v];
                        hasAny = YES;
                    }
                }
            }

            // Pack all items inside one zero-spacing container so macOS NSTouchBar adds zero inter-item padding
            s_touchBar.defaultItemIdentifiers = hasAny ? @[@"com.timi2506.touchbar.root"] : @[];
        }
    });
}

void touchbar_refresh() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_touchBar) {
            [NSApplication sharedApplication].touchBar = s_touchBar;
            for (NSWindow *win in [NSApplication sharedApplication].windows) {
                win.touchBar = s_touchBar;
            }
        }
    });
}

// -------------------------------------------------------------
// Live Activities C Bridge Functions
// -------------------------------------------------------------

void touchbar_clear_live_activity_buttons() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.pendingLiveButtons) {
            [s_delegate.pendingLiveButtons removeAllObjects];
        }
    });
}

void touchbar_add_live_activity_button(const char *btnId, const char *label, int bgColorArgb,
                                       const void *iconPngBytes, int iconPngLen) {
    NSString *bId = btnId ? [NSString stringWithUTF8String:btnId] : @"";
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSColor *bg = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            if (!s_delegate.pendingLiveButtons) {
                s_delegate.pendingLiveButtons = [NSMutableArray array];
            }
            LiveActivityButtonDef *def = [[LiveActivityButtonDef alloc] init];
            def.btnId = bId;
            def.label = lbl;
            def.bgColor = bg;
            def.icon = img;
            [s_delegate.pendingLiveButtons addObject:def];
        }
    });
}

void touchbar_show_live_activity(const char *activityId, const char *title, const char *subtitle,
                                 int titleColorArgb, int subtitleColorArgb,
                                 int bgColorArgb, int flashColorArgb,
                                 int flashCount, int dismissible,
                                 const void *iconPngBytes, int iconPngLen) {
    NSString *actId = activityId ? [NSString stringWithUTF8String:activityId] : @"";
    NSString *ttl = title ? [NSString stringWithUTF8String:title] : @"";
    NSString *sub = subtitle ? [NSString stringWithUTF8String:subtitle] : @"";
    NSColor *tCol = colorFromArgb(titleColorArgb);
    NSColor *sCol = colorFromArgb(subtitleColorArgb);
    NSColor *bCol = colorFromArgb(bgColorArgb);
    NSColor *fCol = colorFromArgb(flashColorArgb);
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate || !s_touchBar) return;

        if (!s_delegate.liveActivityView) {
            __weak typeof(s_delegate) weakDel = s_delegate;
            MinecraftLiveActivityView *lv = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, 680, 30)];
            lv.onDismissCallback = ^{
                if (weakDel.callback) {
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
                }
            };
            lv.onActionCallback = ^(int index, NSString *btnId) {
                if (weakDel.callback) {
                    const char *cId = [btnId UTF8String];
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
                }
            };
            s_delegate.liveActivityView = lv;
        }

        [s_delegate.liveActivityView updateWithActivityId:actId
                                                    title:ttl
                                                 subtitle:sub
                                               titleColor:tCol
                                            subtitleColor:sCol
                                                  bgColor:bCol
                                               flashColor:fCol
                                               flashCount:flashCount
                                              dismissible:(dismissible != 0)
                                                     icon:img
                                                  buttons:[s_delegate.pendingLiveButtons copy]];

        s_touchBar.defaultItemIdentifiers = @[@"com.timi2506.touchbar.live_activity"];
        [NSApplication sharedApplication].touchBar = s_touchBar;
        for (NSWindow *win in [NSApplication sharedApplication].windows) {
            win.touchBar = s_touchBar;
        }
    });
}

void touchbar_hide_live_activity() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.liveActivityView) {
            [s_delegate.liveActivityView stopFlashAnimation];
        }
    });
}
