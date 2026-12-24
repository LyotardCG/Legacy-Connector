#version 120
// Legacy Connector test pack: untextured draws, same uniforms as gbuffers_textured.
varying vec4 color;
varying float dist;

void main() {
    gl_Position = ftransform();
    color = gl_Color;
    dist = length((gl_ModelViewMatrix * gl_Vertex).xyz);
}
