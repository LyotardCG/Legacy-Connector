#version 120
// Legacy Connector test pack: discards below alphaTestRef and fogs by fogMode / fogStart / fogEnd / fogDensity / fogColor, as OptiFine packs do.
uniform sampler2D texture;
uniform float alphaTestRef;
uniform int fogMode;
uniform float fogStart;
uniform float fogEnd;
uniform float fogDensity;
uniform vec3 fogColor;
varying vec2 texcoord;
varying vec4 color;
varying float dist;

void main() {
    vec4 c = texture2D(texture, texcoord) * color;
    if (c.a < alphaTestRef) discard;
    float visible = 1.0;
    if (fogMode == 9729) visible = clamp((fogEnd - dist) / max(fogEnd - fogStart, 1e-4), 0.0, 1.0);
    else if (fogMode == 2048) visible = exp(-fogDensity * dist);
    else if (fogMode == 2049) visible = exp(-(fogDensity * dist) * (fogDensity * dist));
/* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(mix(fogColor, c.rgb, visible), 1.0);
}
