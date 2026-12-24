#version 150

// Legacy Connector: the core program of the NEW_ENTITY vertex format that 1.17-1.19.4 had (GameRenderer.getNewEntityShader), which 1.20 dropped
// together with its getter. Written for the layer; like that program it takes the texture and the vertex colour and nothing else of the format.

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec2 texCoord0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    texCoord0 = UV0;
}
