#version 120
// Legacy Connector test pack: reads the OptiFine uniforms a legacy alpha test and fog reach (scenario fixed1165-pack).
varying vec2 texcoord;
varying vec4 color;
varying float dist;

void main() {
    gl_Position = ftransform();
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    color = gl_Color;
    dist = length((gl_ModelViewMatrix * gl_Vertex).xyz);
}
