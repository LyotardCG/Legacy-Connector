#version 120
// Legacy Connector test pack: untextured draws; discards below alphaTestRef and fogs by the OptiFine fog uniforms.
uniform float alphaTestRef;
uniform int fogMode;
uniform float fogStart;
uniform float fogEnd;
uniform float fogDensity;
uniform vec3 fogColor;
varying vec4 color;
varying float dist;

void main() {
    vec4 c = color;
    if (c.a < alphaTestRef) discard;
    float visible = 1.0;
    if (fogMode == 9729) visible = clamp((fogEnd - dist) / max(fogEnd - fogStart, 1e-4), 0.0, 1.0);
    else if (fogMode == 2048) visible = exp(-fogDensity * dist);
    else if (fogMode == 2049) visible = exp(-(fogDensity * dist) * (fogDensity * dist));
/* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(mix(fogColor, c.rgb, visible), 1.0);
}
