import React from 'react';
import SoilVisionBase from './SoilVisionBase';
import SoilCropPlanner from './SoilCropPlanner.jsx';

const SoilDetection = () => (
  <SoilVisionBase
    title="Soil observations & crop planning"
    subtitle="Explore a soil photo, review preliminary crop ideas and compare your own cost and yield assumptions."
    mode="detection"
    badge="Soil and crop planning"
    accent="amber"
    features={[
      'Visible soil features',
      'Possible soil type, with uncertainty',
      'Soil test guidance',
    ]}
    howItWorks={[
      { step: '1', title: 'Upload soil photo', desc: 'Take a clear photo of your soil' },
      { step: '2', title: 'Review observations', desc: 'Confirm soil type with testing' },
      { step: '3', title: 'Explore crop ideas', desc: 'Consider climate, water and local conditions' },
    ]}
  ><SoilCropPlanner /></SoilVisionBase>
);

export default SoilDetection;

