package legacyconnector.vb1_7_3.net.minecraft.client.render.block;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.BlockView;
import legacyconnector.vb1_7_3.net.minecraft.client.render.Tessellator;

/** Standard cuboid helper used by ModLoader's custom block render callbacks. */
public class BlockRenderManager {
    public BlockView blockView;
    public int textureOverride=-1;
    public boolean flipTextureHorizontally,renderAllSides;
    public boolean inventoryColorEnabled=true;
    public static boolean isSideLit(int type){return type==0||type==13||type==10||type==11||type==16||org.kylebeep.legacyconnector.vb1_7_3.BlockRenderB173.fullItem(type);}
    public BlockRenderManager(){}
    public BlockRenderManager(BlockView view){blockView=view;}
    /**
     * Beta's block-as-item drawing, around the origin. Order, corners and texture coordinates are those of the original class; a type it drew
     * nothing for only sets the colour. One difference on purpose: the block gets its bounds back afterwards. Beta left the last box in it,
     * which nothing saw while one thread drew and ran the world; here other threads read the same block's bounds.
     */
    public void render(Block block,int metadata,float brightness){
        if(inventoryColorEnabled){
            int color=block.getColor(metadata);
            legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11.glColor4f(((color>>16)&255)/255F*brightness,((color>>8)&255)/255F*brightness,(color&255)/255F*brightness,1);
        }
        int type=block.getRenderType();
        switch(type){
            case 0,16,13,10,11->renderBoxes(block,type==16?1:metadata,type);
            case 1->renderPlant(()->renderCross(block,metadata,-.5,-.5,-.5));
            case 2->renderPlant(()->renderTiltedTorch(block,-.5,-.5,-.5,0,0));
            case 6->renderPlant(()->renderCrop(block,metadata,-.5,-.5,-.5));
            default->{
                // ModLoader's own types: its patched renderer handed them to the mod that registered the type
                var mod=org.kylebeep.legacyconnector.vb1_7_3.BlockRenderB173.renderer(type);
                if(mod!=null)mod.RenderInvBlock(this,block,metadata,type);
            }
        }
    }
    /** The boxes Beta drew one after the other for a stairs item: the full-height half in front, the low half behind. */
    public static final float[][] ITEM_STAIRS={{0,0,0,1,1,.5F},{0,0,.5F,1,.5F,1}};
    /** A fence item: two posts and two rails. */
    public static final float[][] ITEM_FENCE={{.375F,0,0,.625F,1,.25F},{.375F,0,.75F,.625F,1,1},{.4375F,.8125F,-.125F,.5625F,.9375F,1.125F},{.4375F,.3125F,-.125F,.5625F,.4375F,1.125F}};
    /** How far a cactus item's four sides stand inside its box. */
    public static final float CACTUS_INSET=.0625F;
    private void renderBoxes(Block block,int metadata,int type){
        double[] saved={block.minX,block.minY,block.minZ,block.maxX,block.maxY,block.maxZ};
        legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11.glTranslatef(-.5F,-.5F,-.5F);
        try{
            if(type==10||type==11){
                for(float[] b:type==10?ITEM_STAIRS:ITEM_FENCE){block.setBoundingBox(b[0],b[1],b[2],b[3],b[4],b[5]);drawCuboid(block,SIDE_ONLY,0);}
            }else if(type==13){
                // cactus: the four sides stand a pixel inside the box
                block.setupRenderBoundingBox();drawCuboid(block,SIDE_ONLY,CACTUS_INSET);
            }else{
                block.setupRenderBoundingBox();drawCuboid(block,metadata,0);
            }
        }finally{
            block.minX=saved[0];block.minY=saved[1];block.minZ=saved[2];block.maxX=saved[3];block.maxY=saved[4];block.maxZ=saved[5];
            legacyconnector.vb1_7_3.org.lwjgl.opengl.GL11.glTranslatef(.5F,.5F,.5F);
        }
    }
    /** Flat shapes are one batch whose normal points down. */
    private static void renderPlant(Runnable shape){start(0,-1,0);shape.run();Tessellator.INSTANCE.draw();}
    private static void start(float nx,float ny,float nz){
        Tessellator.INSTANCE.startQuads();Tessellator.INSTANCE.normal(nx,ny,nz);
        if(org.kylebeep.legacyconnector.vb1_7_3.RendererContextB173.active()){
            int color=org.kylebeep.legacyconnector.vb1_7_3.RendererContextB173.argb();
            Tessellator.INSTANCE.color(color&0xFFFFFF,(color>>>24)&255);
        }
    }
    /** In place of the metadata: the block's texture for the side alone, as Beta asked stairs, fences and cacti whatever the stack's damage. */
    private static final int SIDE_ONLY=Integer.MIN_VALUE;
    private static final float[][] NORMALS={{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
    private void drawCuboid(Block block,int metadata,float inset){
        for(int side=0;side<6;side++){
            var normal=NORMALS[side];start(normal[0],normal[1],normal[2]);
            face(block,-normal[0]*inset,0,-normal[2]*inset,side,metadata==SIDE_ONLY?block.getTexture(side):block.getTexture(side,metadata));Tessellator.INSTANCE.draw();
        }
    }
    /** Texel of a tile's left edge. A negative index wraps as in Beta; one past 255 is the layer's own (its ModLoader hands out more tiles than Beta's sheet held). */
    private static int tileU(int tex){return tex<0?(tex&15)<<4:tex%16*16;}
    private static int tileV(int tex){return tex<0?tex&240:tex/16*16;}
    private static void upright(double xa,double za,double xb,double zb,double y,double u0,double u1,double v0,double v1){
        Tessellator t=Tessellator.INSTANCE;
        t.vertex(xa,y+1,za,u0,v0);t.vertex(xa,y,za,u0,v1);t.vertex(xb,y,zb,u1,v1);t.vertex(xb,y+1,zb,u1,v0);
    }
    /** Beta {@code renderCross}: two crossed squares, each drawn from both sides. */
    public void renderCross(Block block,int metadata,double x,double y,double z){
        int tex=block.getTexture(0,metadata);if(textureOverride>=0)tex=textureOverride;
        int tu=tileU(tex),tv=tileV(tex);double u0=tu/256F,u1=(tu+15.99F)/256F,v0=tv/256F,v1=(tv+15.99F)/256F;
        double xa=x+.5-.45F,xb=x+.5+.45F,za=z+.5-.45F,zb=z+.5+.45F;
        upright(xa,za,xb,zb,y,u0,u1,v0,v1);upright(xb,zb,xa,za,y,u0,u1,v0,v1);
        upright(xa,zb,xb,za,y,u0,u1,v0,v1);upright(xb,za,xa,zb,y,u0,u1,v0,v1);
    }
    /** Beta {@code renderCrop}: two pairs of parallel squares, each drawn from both sides. */
    public void renderCrop(Block block,int metadata,double x,double y,double z){
        int tex=block.getTexture(0,metadata);if(textureOverride>=0)tex=textureOverride;
        int tu=tileU(tex),tv=tileV(tex);double u0=tu/256F,u1=(tu+15.99F)/256F,v0=tv/256F,v1=(tv+15.99F)/256F;
        double xa=x+.5-.25,xb=x+.5+.25,za=z+.5-.5,zb=z+.5+.5;
        upright(xa,za,xa,zb,y,u0,u1,v0,v1);upright(xa,zb,xa,za,y,u0,u1,v0,v1);
        upright(xb,zb,xb,za,y,u0,u1,v0,v1);upright(xb,za,xb,zb,y,u0,u1,v0,v1);
        xa=x+.5-.5;xb=x+.5+.5;za=z+.5-.25;zb=z+.5+.25;
        upright(xa,za,xb,za,y,u0,u1,v0,v1);upright(xb,za,xa,za,y,u0,u1,v0,v1);
        upright(xb,zb,xa,zb,y,u0,u1,v0,v1);upright(xa,zb,xb,zb,y,u0,u1,v0,v1);
    }
    /** Beta {@code renderTiltedTorch}: the cap, then the four sides as whole tiles, the foot moved by {@code tiltX}/{@code tiltZ}. */
    public void renderTiltedTorch(Block block,double x,double y,double z,double tiltX,double tiltZ){
        int tex=block.getTexture(0);if(textureOverride>=0)tex=textureOverride;
        int tu=tileU(tex),tv=tileV(tex);float u0=tu/256F,u1=(tu+15.99F)/256F,v0=tv/256F,v1=(tv+15.99F)/256F;
        Tessellator t=Tessellator.INSTANCE;
        double cu0=u0+.02734375,cv0=v0+.0234375,cu1=u0+.03515625,cv1=v0+.03125,w=.0625,h=.625;
        x+=.5;z+=.5;double xa=x-.5,xb=x+.5,za=z-.5,zb=z+.5,cx=x+tiltX*(1-h),cz=z+tiltZ*(1-h);
        t.vertex(cx-w,y+h,cz-w,cu0,cv0);t.vertex(cx-w,y+h,cz+w,cu0,cv1);t.vertex(cx+w,y+h,cz+w,cu1,cv1);t.vertex(cx+w,y+h,cz-w,cu1,cv0);
        t.vertex(x-w,y+1,za,u0,v0);t.vertex(x-w+tiltX,y,za+tiltZ,u0,v1);t.vertex(x-w+tiltX,y,zb+tiltZ,u1,v1);t.vertex(x-w,y+1,zb,u1,v0);
        t.vertex(x+w,y+1,zb,u0,v0);t.vertex(x+w+tiltX,y,zb+tiltZ,u0,v1);t.vertex(x+w+tiltX,y,za+tiltZ,u1,v1);t.vertex(x+w,y+1,za,u1,v0);
        t.vertex(xa,y+1,z+w,u0,v0);t.vertex(xa+tiltX,y,z+w+tiltZ,u0,v1);t.vertex(xb+tiltX,y,z+w+tiltZ,u1,v1);t.vertex(xb,y+1,z+w,u1,v0);
        t.vertex(xb,y+1,z-w,u0,v0);t.vertex(xb+tiltX,y,z-w+tiltZ,u0,v1);t.vertex(xa+tiltX,y,z-w+tiltZ,u1,v1);t.vertex(xa,y+1,z-w,u1,v0);
    }
    public boolean render(Block b,int x,int y,int z){return renderBlock(b,x,y,z);}
    public boolean renderFence(Block b,int x,int y,int z){
        double[] saved={b.minX,b.minY,b.minZ,b.maxX,b.maxY,b.maxZ};
        try{
            b.setBoundingBox(.375F,0,.375F,.625F,1,.625F);renderBlock(b,x,y,z);
            boolean west=blockView.getBlockId(x-1,y,z)==b.id,east=blockView.getBlockId(x+1,y,z)==b.id;
            boolean north=blockView.getBlockId(x,y,z-1)==b.id,south=blockView.getBlockId(x,y,z+1)==b.id;
            boolean alongX=west||east,alongZ=north||south;if(!alongX&&!alongZ)alongX=true;
            for(float low:new float[]{.75F,.375F}){
                if(alongX){b.setBoundingBox(west?0:.4375F,low,.4375F,east?1:.5625F,low+.1875F,.5625F);renderBlock(b,x,y,z);}
                if(alongZ){b.setBoundingBox(.4375F,low,north?0:.4375F,.5625F,low+.1875F,south?1:.5625F);renderBlock(b,x,y,z);}
            }return true;
        }finally{b.minX=saved[0];b.minY=saved[1];b.minZ=saved[2];b.maxX=saved[3];b.maxY=saved[4];b.maxZ=saved[5];}
    }
    /** Beta {@code getFluidHeight}: the surface height at a block, averaged over the four corners it touches. */
    private float fluidHeight(Block b,int x,int y,int z){
        float total=0;int count=0;
        for(int i=0;i<4;i++){
            int cx=x-(i&1),cz=z-(i>>1&1);
            if(blockView.getMaterial(cx,y+1,cz)==b.material)return 1.0F;
            var m=blockView.getMaterial(cx,y,cz);
            if(m==b.material){
                int meta=blockView.getBlockMeta(cx,y,cz);
                if(meta>=8||meta==0){total+=legacyconnector.vb1_7_3.net.minecraft.block.LiquidBlock.getFluidHeightFromMeta(meta)*10F;count+=10;}
                total+=legacyconnector.vb1_7_3.net.minecraft.block.LiquidBlock.getFluidHeightFromMeta(meta);count++;
            }else if(!m.blocksMovement()){total++;count++;}
        }
        return 1.0F-total/count;
    }
    private static void fluidVertex(double x,double y,double z,double u,double v){Tessellator.INSTANCE.vertex(x,y,z,u/256.0,v/256.0);}
    /** Beta {@code renderBlockFluids}: a fluid block with a sloped surface and flowing-texture rotation; hidden faces are skipped. */
    public boolean renderFluid(Block b,int x,int y,int z){
        int tint=b.getColorMultiplier(blockView,x,y,z);
        float cr=((tint>>16)&255)/255F,cg=((tint>>8)&255)/255F,cb=(tint&255)/255F;
        boolean top=renderAllSides||b.isSideVisible(blockView,x,y+1,z,1),bottom=renderAllSides||b.isSideVisible(blockView,x,y-1,z,0);
        boolean[] side={renderAllSides||b.isSideVisible(blockView,x,y,z-1,2),renderAllSides||b.isSideVisible(blockView,x,y,z+1,3),
                renderAllSides||b.isSideVisible(blockView,x-1,y,z,4),renderAllSides||b.isSideVisible(blockView,x+1,y,z,5)};
        if(!top&&!bottom&&!side[0]&&!side[1]&&!side[2]&&!side[3])return false;
        boolean drawn=false;
        int meta=blockView.getBlockMeta(x,y,z);
        float h00=fluidHeight(b,x,y,z),h01=fluidHeight(b,x,y,z+1),h11=fluidHeight(b,x+1,y,z+1),h10=fluidHeight(b,x+1,y,z);
        if(top){
            drawn=true;
            int tex=b.getTexture(1,meta);
            float angle=(float)legacyconnector.vb1_7_3.net.minecraft.block.LiquidBlock.getFlowingAngle(blockView,x,y,z,b.material);
            if(angle>-999F)tex=b.getTexture(2,meta);
            int u0=(tex&15)<<4,v0=tex&0xF0;
            double cu=u0+8D,cv=v0+8D;
            if(angle<-999F)angle=0;else{cu=u0+16D;cv=v0+16D;}
            float sa=net.minecraft.util.Mth.sin(angle)*8F,ca=net.minecraft.util.Mth.cos(angle)*8F;
            Tessellator.INSTANCE.color(cr,cg,cb);
            fluidVertex(x,y+h00,z,cu-ca-sa,cv-ca+sa);
            fluidVertex(x,y+h01,z+1,cu-ca+sa,cv+ca+sa);
            fluidVertex(x+1,y+h11,z+1,cu+ca+sa,cv+ca-sa);
            fluidVertex(x+1,y+h10,z,cu+ca-sa,cv-ca-sa);
        }
        if(bottom){
            Tessellator.INSTANCE.color(cr*.5F,cg*.5F,cb*.5F);
            face(b,x,y,z,0,b.getTexture(0,meta));
            drawn=true;
        }
        for(int i=0;i<4;i++){
            if(!side[i])continue;
            int tex=b.getTexture(i+2,meta);
            int u0=(tex&15)<<4,v0=tex&0xF0;
            float ha,hb;double xa,xb,za,zb;
            if(i==0){ha=h00;hb=h10;xa=x;xb=x+1;za=z;zb=z;}
            else if(i==1){ha=h11;hb=h01;xa=x+1;xb=x;za=z+1;zb=z+1;}
            else if(i==2){ha=h01;hb=h00;xa=x;xb=x;za=z+1;zb=z;}
            else{ha=h10;hb=h11;xa=x+1;xb=x+1;za=z;zb=z+1;}
            double ua=u0,ub=u0+16-0.01,va=v0+(1F-ha)*16F,vb=v0+(1F-hb)*16F,vBottom=v0+16-0.01;
            float shade=i<2?0.8F:0.6F;
            Tessellator.INSTANCE.color(cr*shade,cg*shade,cb*shade);
            fluidVertex(xa,y+ha,za,ua,va);
            fluidVertex(xb,y+hb,zb,ub,vb);
            fluidVertex(xb,y,zb,ub,vBottom);
            fluidVertex(xa,y,za,ua,vBottom);
            drawn=true;
        }
        return drawn;
    }
    private static final int[][] NEIGHBOURS={{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
    /** Beta renderStandardBlock: each face is drawn only when the block's own isSideVisible accepts the neighbour position. */
    public boolean renderBlock(Block b,int x,int y,int z){
        for(int side=0;side<6;side++){
            var d=NEIGHBOURS[side];
            if(blockView!=null&&!renderAllSides&&!b.isSideVisible(blockView,x+d[0],y+d[1],z+d[2],side))continue;
            int tex=textureOverride>=0?textureOverride:b.getTextureId(blockView,x,y,z,side);
            boolean flip=flipTextureHorizontally,door=tex<0&&side>1&&b.getRenderType()==7;
            if(door){flipTextureHorizontally=true;tex=-tex;}
            face(b,x,y,z,side,tex);
            flipTextureHorizontally=flip;
        }
        return true;
    }
    public boolean renderFlat(Block b,int x,int y,int z,float r,float g,float blue){Tessellator.INSTANCE.color(r,g,blue);return renderBlock(b,x,y,z);}
    public boolean renderSmooth(Block b,int x,int y,int z,float r,float g,float blue){return renderFlat(b,x,y,z,r,g,blue);}
    public void renderWithTexture(Block b,int x,int y,int z,int tex){int old=textureOverride;try{textureOverride=tex;renderBlock(b,x,y,z);}finally{textureOverride=old;}}
    public void renderWithoutCulling(Block b,int x,int y,int z){boolean old=renderAllSides;renderAllSides=true;try{renderBlock(b,x,y,z);}finally{renderAllSides=old;}}
    /**
     * Beta's {@code renderBlockFallingSand}: the six faces of a block that is an entity, centred on the origin, each lit by the brighter of
     * the entity's own cell and the cell the face looks at, with Beta's fixed shade per side.
     */
    public void renderFallingBlockEntity(Block block,legacyconnector.vb1_7_3.net.minecraft.world.World world,int x,int y,int z){
        Tessellator tessellator=Tessellator.INSTANCE;
        tessellator.startQuads();
        float own=block.getLuminance(world,x,y,z);
        int[][] neighbours={{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
        float[] shades={.5F,1F,.8F,.8F,.6F,.6F};
        for(int side=0;side<6;side++){
            int[] cell=neighbours[side];
            float shade=shades[side]*Math.max(own,block.getLuminance(world,x+cell[0],y+cell[1],z+cell[2]));
            tessellator.color(shade,shade,shade);
            face(block,-.5,-.5,-.5,side,block.getTexture(side));
        }
        tessellator.draw();
    }
    public void renderBottomFace(Block b,double x,double y,double z,int tex){face(b,x,y,z,0,tex);}
    public void renderTopFace(Block b,double x,double y,double z,int tex){face(b,x,y,z,1,tex);}
    public void renderEastFace(Block b,double x,double y,double z,int tex){face(b,x,y,z,2,tex);}
    public void renderWestFace(Block b,double x,double y,double z,int tex){face(b,x,y,z,3,tex);}
    public void renderNorthFace(Block b,double x,double y,double z,int tex){face(b,x,y,z,4,tex);}
    public void renderSouthFace(Block b,double x,double y,double z,int tex){face(b,x,y,z,5,tex);}
    /** One face of the block's bounds: corners in Beta's order, the texture mirrored on sides 2 and 5 as Beta drew it. */
    private void face(Block b,double x,double y,double z,int side,int tex){
        if(textureOverride>=0)tex=textureOverride;
        double a=b.minX,c=b.minY,e=b.minZ,d=b.maxX,f=b.maxY,g=b.maxZ;
        double tu=tileU(tex),tv=tileV(tex);
        boolean flat=side<2,alongX=side<4;
        double min=alongX?a:e,max=alongX?d:g;
        double near=tu+min*16,far=tu+max*16-.01;
        if(!flat&&flipTextureHorizontally){double swap=near;near=far;far=swap;}
        if(min<0||max>1){near=tu;far=tu+15.99F;}
        double top=flat?tv+e*16:tv+16-f*16,bottom=flat?tv+g*16-.01:tv+16-c*16-.01;
        if(flat?e<0||g>1:c<0||f>1){top=tv;bottom=tv+15.99F;}
        near/=256;far/=256;top/=256;bottom/=256;
        Tessellator t=Tessellator.INSTANCE;
        switch(side){
            case 0->{t.vertex(x+a,y+c,z+g,near,bottom);t.vertex(x+a,y+c,z+e,near,top);t.vertex(x+d,y+c,z+e,far,top);t.vertex(x+d,y+c,z+g,far,bottom);}
            case 1->{t.vertex(x+d,y+f,z+g,far,bottom);t.vertex(x+d,y+f,z+e,far,top);t.vertex(x+a,y+f,z+e,near,top);t.vertex(x+a,y+f,z+g,near,bottom);}
            case 2->{t.vertex(x+a,y+f,z+e,far,top);t.vertex(x+d,y+f,z+e,near,top);t.vertex(x+d,y+c,z+e,near,bottom);t.vertex(x+a,y+c,z+e,far,bottom);}
            case 3->{t.vertex(x+a,y+f,z+g,near,top);t.vertex(x+a,y+c,z+g,near,bottom);t.vertex(x+d,y+c,z+g,far,bottom);t.vertex(x+d,y+f,z+g,far,top);}
            case 4->{t.vertex(x+a,y+f,z+g,far,top);t.vertex(x+a,y+f,z+e,near,top);t.vertex(x+a,y+c,z+e,near,bottom);t.vertex(x+a,y+c,z+g,far,bottom);}
            default->{t.vertex(x+d,y+c,z+g,near,bottom);t.vertex(x+d,y+c,z+e,far,bottom);t.vertex(x+d,y+f,z+e,far,top);t.vertex(x+d,y+f,z+g,near,top);}
        }
    }
}
