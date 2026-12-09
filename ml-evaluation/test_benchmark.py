import unittest
import numpy as np
from benchmark import generate, run, WEIGHTS

class BenchmarkTests(unittest.TestCase):
    def test_seeded_data_and_features(self):
        x,y,g = generate()
        xx,yy,gg = generate()
        np.testing.assert_array_equal(x,xx)
        np.testing.assert_array_equal(y,yy)
        np.testing.assert_array_equal(g,gg)
        self.assertEqual(x.shape,(3600,7))
        self.assertTrue(np.all((x>=0)&(x<=1)))
        self.assertAlmostEqual(float(WEIGHTS.sum()),1.0)

    def test_no_group_leakage_and_finite_metrics(self):
        result = run()
        self.assertEqual(result["group_overlap"],0)
        self.assertEqual(result["train_groups"]+result["test_groups"],600)
        for metrics in result["metrics"].values():
            self.assertTrue(all(np.isfinite(v) for v in metrics.values()))
            self.assertTrue(0<=metrics["roc_auc"]<=1)
            self.assertTrue(0<=metrics["brier"]<=1)
